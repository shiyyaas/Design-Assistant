package com.fashyy.app

import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class WardrobeApi(
    baseUrl: String,
    private val token: String?,
) {
    private val base: String

    init {
        val uri = Uri.parse(baseUrl.trim())
        val local = uri.host in setOf("127.0.0.1", "localhost", "10.0.2.2")
        require(uri.scheme == "https" || (BuildConfig.ALLOW_CLEARTEXT && local)) {
            "Use an HTTPS service URL. Plain HTTP is allowed only for local development."
        }
        base = baseUrl.trim().trimEnd('/') + "/"
    }

    private val connections = java.util.concurrent.ConcurrentHashMap.newKeySet<HttpURLConnection>()
    fun cancel() = connections.forEach { it.disconnect() }

    fun verify() {
        val health = JSONObject(request("GET", "healthz"))
        require(health.optString("status") == "ok" && health.optString("db") == "ok") {
            "Server or database unavailable."
        }
        listGarments()
        looks()
    }

    fun original(id: String) = requestBytes("garments/${encode(id)}/original")
    fun result(id: String) = RunwayJson.parse(JSONObject(request("GET", "runway/${encode(id)}")))
    fun erase(id: String, rect: JSONObject): Garment {
        val body = JSONObject().put("rects", JSONArray().put(rect))
        return GarmentJson.parseGarment(JSONObject(request("POST", "garments/${encode(id)}/erase",
            body.toString().toByteArray(), "application/json")))
    }
    fun looks(): List<Look> = pages("looks") { array ->
        List(array.length()) { parseLook(array.getJSONObject(it)) }
    }
    fun saveLook(look: Look): Look {
        val create = look.id.isEmpty()
        val json = look.json().apply { remove("id") }
        val path = if (create) "looks" else "looks/${encode(look.id)}"
        return parseLook(JSONObject(request(if (create) "POST" else "PATCH", path,
            json.toString().toByteArray(), "application/json")))
    }
    fun deleteLook(id: String) { request("DELETE", "looks/${encode(id)}") }

    private fun <T> pages(path: String, parse: (JSONArray) -> List<T>): List<T> {
        val result = mutableListOf<T>()
        do {
            val page = parse(JSONArray(request("GET", "$path${if ('?' in path) "&" else "?"}limit=200&offset=${result.size}")))
            result.addAll(page)
        } while (page.size == 200)
        return result
    }

    fun listGarments(category: String? = null, needsAnchors: Boolean = false): List<Garment> {
        val query = buildString {
            append("garments")
            if (!category.isNullOrBlank() && category != "All") {
                append("&category=")
                append(URLEncoder.encode(category, Charsets.UTF_8.name()))
            }
            if (needsAnchors) {
                append("&needs_anchors=true")
            }
        }
        return pages(query.replaceFirst('&', '?'), GarmentJson::parseGarments)
    }

    fun getGarmentTexture(garmentId: String): ByteArray =
        requestBytes("garments/${encode(garmentId)}/texture")

    fun uploadGarment(
        bytes: ByteArray,
        fileName: String,
        contentType: String,
        mode: String,
        category: String? = null,
    ): UploadResult {
        val boundary = "----Fashyy${System.currentTimeMillis()}"
        val body = ByteArrayOutputStream()
        val output = BufferedOutputStream(body)
        fun field(name: String, value: String) {
            output.write("--$boundary\r\n".toByteArray())
            output.write("Content-Disposition: form-data; name=\"$name\"\r\n\r\n".toByteArray())
            output.write(value.toByteArray())
            output.write("\r\n".toByteArray())
        }

        output.write("--$boundary\r\n".toByteArray())
        output.write(
            "Content-Disposition: form-data; name=\"file\"; filename=\"$fileName\"\r\n".toByteArray(),
        )
        output.write("Content-Type: $contentType\r\n\r\n".toByteArray())
        output.write(bytes)
        output.write("\r\n".toByteArray())
        field("mode", mode)
        if (!category.isNullOrBlank()) {
            field("category", category)
        }
        output.write("--$boundary--\r\n".toByteArray())
        output.flush()

        val text = request(
            "POST",
            "garments",
            body.toByteArray(),
            "multipart/form-data; boundary=$boundary",
        )
        val value = JSONObject(text)
        val flags = value.optJSONArray("flags")?.let { array ->
            (0 until array.length()).map { array.getString(it) }
        } ?: emptyList()
        return UploadResult(
            garment = GarmentJson.parseGarment(value.getJSONObject("garment")),
            flags = flags,
            removedSkinFraction = value.optDouble("removed_skin_fraction", 0.0),
            suggestedCategory = value.optString("suggested_category").takeIf { it.isNotBlank() },
            suggestedConfidence = if (value.has("suggested_confidence") && !value.isNull("suggested_confidence")) {
                value.getDouble("suggested_confidence")
            } else {
                null
            },
        )
    }

    fun patchGarment(
        garmentId: String,
        category: String? = null,
        anchors: GarmentAnchors? = null,
        anchorsVerified: Boolean? = null,
    ): Garment {
        val body = JSONObject()
        if (!category.isNullOrBlank()) {
            body.put("category", category)
        }
        if (anchors != null) {
            body.put("anchors", GarmentJson.anchorsToJson(anchors))
        }
        if (anchorsVerified != null) {
            body.put("anchors_verified", anchorsVerified)
        }
        val text = request(
            "PATCH",
            "garments/${encode(garmentId)}",
            body.toString().toByteArray(),
            "application/json",
        )
        return GarmentJson.parseGarment(JSONObject(text))
    }

    fun deleteGarment(garmentId: String) {
        request("DELETE", "garments/${encode(garmentId)}")
    }

    fun analyzeRunway(
        video: InputStream,
        fileName: String,
        contentType: String,
        reference: InputStream? = null,
        referenceName: String? = null,
    ): RunwayAnalysis {
        val boundary = "----FashyyRunway${System.currentTimeMillis()}"
        val connection = open("POST", "runway/analyze")
        try {
            connection.doOutput = true
            connection.setChunkedStreamingMode(0)
            connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            connection.outputStream.use { raw ->
                val output = BufferedOutputStream(raw)
                writeFile(output, boundary, "file", fileName, contentType, video)
                if (reference != null && referenceName != null) {
                    writeFile(output, boundary, "reference", referenceName, contentType, reference)
                }
                output.write("--$boundary--\r\n".toByteArray())
                output.flush()
            }
            val status = connection.responseCode
            val text = responseText(connection, status)
            if (status !in 200..299) {
                throw error(status, text)
            }
            return RunwayJson.parse(JSONObject(text))
        } finally {
            connections.remove(connection)
            connection.disconnect()
        }
    }

    fun deleteRunway(runId: String) {
        request("DELETE", "runway/${encode(runId)}")
    }

    private fun writeFile(
        output: BufferedOutputStream,
        boundary: String,
        field: String,
        fileName: String,
        contentType: String,
        input: InputStream,
    ) {
        output.write("--$boundary\r\n".toByteArray())
        output.write(
            "Content-Disposition: form-data; name=\"$field\"; filename=\"$fileName\"\r\n".toByteArray(),
        )
        output.write("Content-Type: $contentType\r\n\r\n".toByteArray())
        input.copyTo(output)
        output.write("\r\n".toByteArray())
    }

    private fun responseText(connection: HttpURLConnection, status: Int): String {
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        return stream?.bufferedReader()?.use { it.readText() } ?: ""
    }

    private fun request(
        method: String,
        path: String,
        body: ByteArray? = null,
        contentType: String? = null,
    ): String {
        val connection = open(method, path)
        try {
            if (body != null) {
                connection.doOutput = true
                connection.setFixedLengthStreamingMode(body.size)
                if (contentType != null) {
                    connection.setRequestProperty("Content-Type", contentType)
                }
                connection.outputStream.use { it.write(body) }
            }

            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
            if (status !in 200..299) {
                throw error(status, text)
            }
            return text
        } finally {
            connections.remove(connection)
            connection.disconnect()
        }
    }

    private fun requestBytes(path: String): ByteArray {
        val connection = open("GET", path)
        try {
            val status = connection.responseCode
            if (status !in 200..299) {
                val text = connection.errorStream?.bufferedReader()?.use { it.readText() } ?: ""
                throw error(status, text)
            }
            return connection.inputStream.use { it.readBytes() }
        } finally {
            connections.remove(connection)
            connection.disconnect()
        }
    }

    private fun open(method: String, path: String): HttpURLConnection =
        (URL(base + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connections.add(this)
            instanceFollowRedirects = false
            connectTimeout = 15_000
            readTimeout = 30_000
            useCaches = false
            setRequestProperty("Accept", "application/json")
            if (!token.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer ${token.trim()}")
            }
        }

    private fun error(status: Int, body: String): ApiException {
        val parsed = runCatching { JSONObject(body).optJSONObject("error") }.getOrNull()
        val code = parsed?.optString("code")?.takeIf { it.isNotBlank() }
        val message = parsed?.optString("message")?.takeIf { it.isNotBlank() }
        return ApiException(status, code, message ?: body.ifBlank { "The API returned $status." })
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, Charsets.UTF_8.name())
}
