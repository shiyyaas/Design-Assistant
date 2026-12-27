using System.Net;
using System.Net.Http.Headers;
using System.Text;
using System.Text.Json;
using System.Text.Json.Serialization;

namespace Fashyy.Desktop.Core;

public sealed class ApiClient : IDisposable
{
    private static readonly JsonSerializerOptions JsonOptions = new()
    {
        PropertyNameCaseInsensitive = true,
        PropertyNamingPolicy = JsonNamingPolicy.CamelCase,
    };

    private readonly HttpClient _http;

    public ApiClient(AppSettings settings, HttpClient? httpClient = null)
    {
        Settings = settings;
        _http = httpClient ?? new HttpClient(new HttpClientHandler { AllowAutoRedirect = false }) { Timeout = TimeSpan.FromMinutes(5) };
        _http.BaseAddress = settings.ApiBaseUrl;
        if (settings.ApiToken is { } token)
        {
            _http.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", token);
        }
    }

    public AppSettings Settings { get; }

    public async Task<HealthResponse> GetHealthAsync(CancellationToken cancellationToken = default)
    {
        using var response = await _http.GetAsync("healthz", cancellationToken).ConfigureAwait(false);
        return await ReadAsync<HealthResponse>(response, cancellationToken).ConfigureAwait(false);
    }

    public async Task<IReadOnlyList<Garment>> GetGarmentsAsync(
        string? category = null,
        bool needsAnchors = false,
        int limit = 50,
        int offset = 0,
        CancellationToken cancellationToken = default)
    {
        var query = new List<string>
        {
            $"limit={limit}",
            $"offset={offset}",
        };
        if (!string.IsNullOrWhiteSpace(category))
        {
            query.Add($"category={Uri.EscapeDataString(category)}");
        }
        if (needsAnchors)
        {
            query.Add("needs_anchors=true");
        }

        using var response = await _http
            .GetAsync($"garments?{string.Join('&', query)}", cancellationToken)
            .ConfigureAwait(false);
        return await ReadAsync<List<Garment>>(response, cancellationToken).ConfigureAwait(false);
    }

    public async Task<Garment> GetGarmentAsync(
        string garmentId,
        CancellationToken cancellationToken = default)
    {
        using var response = await _http
            .GetAsync($"garments/{Uri.EscapeDataString(garmentId)}", cancellationToken)
            .ConfigureAwait(false);
        return await ReadAsync<Garment>(response, cancellationToken).ConfigureAwait(false);
    }

    public async Task<UploadResult> UploadGarmentAsync(
        Stream stream,
        string fileName,
        string mode,
        string? category = null,
        CancellationToken cancellationToken = default)
    {
        using var content = new MultipartFormDataContent();
        using var file = new StreamContent(stream);
        file.Headers.ContentType = new MediaTypeHeaderValue(ContentTypeFor(fileName));
        content.Add(file, "file", fileName);
        content.Add(new StringContent(mode), "mode");
        if (!string.IsNullOrWhiteSpace(category))
        {
            content.Add(new StringContent(category), "category");
        }

        using var response = await _http
            .PostAsync("garments", content, cancellationToken)
            .ConfigureAwait(false);
        return await ReadAsync<UploadResult>(response, cancellationToken).ConfigureAwait(false);
    }

    public async Task<Garment> PatchGarmentAsync(
        string garmentId,
        string? category = null,
        GarmentAnchors? anchors = null,
        bool? anchorsVerified = null,
        CancellationToken cancellationToken = default)
    {
        var body = new Dictionary<string, object?>();
        if (!string.IsNullOrWhiteSpace(category))
        {
            body["category"] = category;
        }
        if (anchors is not null)
        {
            body["anchors"] = anchors;
        }
        if (anchorsVerified is not null)
        {
            body["anchors_verified"] = anchorsVerified.Value;
        }

        using var content = new StringContent(
            JsonSerializer.Serialize(body, JsonOptions),
            Encoding.UTF8,
            "application/json");
        using var request = new HttpRequestMessage(
            HttpMethod.Patch,
            $"garments/{Uri.EscapeDataString(garmentId)}")
        {
            Content = content,
        };
        using var response = await _http
            .SendAsync(request, cancellationToken)
            .ConfigureAwait(false);
        return await ReadAsync<Garment>(response, cancellationToken).ConfigureAwait(false);
    }

    public async Task DeleteGarmentAsync(
        string garmentId,
        CancellationToken cancellationToken = default)
    {
        using var response = await _http
            .DeleteAsync($"garments/{Uri.EscapeDataString(garmentId)}", cancellationToken)
            .ConfigureAwait(false);
        if (!response.IsSuccessStatusCode)
        {
            var body = await response.Content.ReadAsStringAsync(cancellationToken).ConfigureAwait(false);
            throw new ApiException(response.StatusCode, body);
        }
    }

    public async Task<byte[]> GetGarmentTextureAsync(
        string garmentId,
        CancellationToken cancellationToken = default)
    {
        using var response = await _http
            .GetAsync($"garments/{Uri.EscapeDataString(garmentId)}/texture", cancellationToken)
            .ConfigureAwait(false);
        if (!response.IsSuccessStatusCode)
        {
            var body = await response.Content.ReadAsStringAsync(cancellationToken).ConfigureAwait(false);
            throw new ApiException(response.StatusCode, body);
        }
        return await response.Content.ReadAsByteArrayAsync(cancellationToken).ConfigureAwait(false);
    }

    public async Task<RunwayAnalysis> AnalyzeRunwayAsync(
        Stream video,
        string fileName,
        Stream? reference = null,
        string? referenceName = null,
        CancellationToken cancellationToken = default)
    {
        using var content = new MultipartFormDataContent();
        using var file = new StreamContent(video);
        file.Headers.ContentType = new MediaTypeHeaderValue(VideoContentTypeFor(fileName));
        content.Add(file, "file", fileName);
        if (reference is not null)
        {
            var referenceContent = new StreamContent(reference);
            referenceContent.Headers.ContentType =
                new MediaTypeHeaderValue(VideoContentTypeFor(referenceName ?? "reference.mp4"));
            content.Add(referenceContent, "reference", referenceName ?? "reference.mp4");
        }

        using var response = await _http
            .PostAsync("runway/analyze", content, cancellationToken)
            .ConfigureAwait(false);
        return await ReadAsync<RunwayAnalysis>(response, cancellationToken).ConfigureAwait(false);
    }

    public async Task DeleteRunwayAsync(
        string runId,
        CancellationToken cancellationToken = default)
    {
        using var response = await _http
            .DeleteAsync($"runway/{Uri.EscapeDataString(runId)}", cancellationToken)
            .ConfigureAwait(false);
        if (!response.IsSuccessStatusCode)
        {
            var body = await response.Content.ReadAsStringAsync(cancellationToken).ConfigureAwait(false);
            throw new ApiException(response.StatusCode, body);
        }
    }

    public async Task DownloadRunwayVideoAsync(
        string runId,
        string destinationPath,
        CancellationToken cancellationToken = default)
    {
        using var response = await _http
            .GetAsync(
                $"runway/{Uri.EscapeDataString(runId)}/video",
                HttpCompletionOption.ResponseHeadersRead,
                cancellationToken)
            .ConfigureAwait(false);
        if (!response.IsSuccessStatusCode)
        {
            var body = await response.Content.ReadAsStringAsync(cancellationToken).ConfigureAwait(false);
            throw new ApiException(response.StatusCode, body);
        }

        await using var source = await response.Content
            .ReadAsStreamAsync(cancellationToken)
            .ConfigureAwait(false);
        await using var destination = File.Create(destinationPath);
        await source.CopyToAsync(destination, cancellationToken).ConfigureAwait(false);
    }

    public async Task<IReadOnlyList<Look>> GetLooksAsync(int offset = 0, CancellationToken ct = default)
    {
        using var response = await _http.GetAsync($"looks?limit=200&offset={offset}", ct);
        return await ReadAsync<List<Look>>(response, ct);
    }

    public async Task<Look> SaveLookAsync(Look look, CancellationToken ct)
    {
        using var request = new HttpRequestMessage(HttpMethod.Patch, $"looks/{Uri.EscapeDataString(look.Id)}")
        {
            Content = new StringContent(JsonSerializer.Serialize(new { look.Items }, JsonOptions), Encoding.UTF8, "application/json")
        };
        using var response = await _http.SendAsync(request, ct);
        return await ReadAsync<Look>(response, ct);
    }

    public async Task<RunwayAnalysis> GetRunAsync(string id, CancellationToken ct)
    {
        using var response = await _http.GetAsync($"runway/{Uri.EscapeDataString(id)}", ct);
        return await ReadAsync<RunwayAnalysis>(response, ct);
    }

    public async Task<byte[]> GetOriginalAsync(string id, CancellationToken ct)
    {
        return await _http.GetByteArrayAsync($"garments/{Uri.EscapeDataString(id)}/original", ct);
    }

    public void Dispose() => _http.Dispose();

    private static async Task<T> ReadAsync<T>(
        HttpResponseMessage response,
        CancellationToken cancellationToken)
    {
        var body = await response.Content.ReadAsStringAsync(cancellationToken).ConfigureAwait(false);
        if (!response.IsSuccessStatusCode)
        {
            throw new ApiException(response.StatusCode, body);
        }

        try
        {
            return JsonSerializer.Deserialize<T>(body, JsonOptions)
                ?? throw new ApiException(response.StatusCode, "The API response was empty.");
        }
        catch (JsonException error)
        {
            throw new ApiException(
                response.StatusCode,
                $"The API response was not valid JSON: {error.Message}");
        }
    }

    private static string ContentTypeFor(string fileName) =>
        Path.GetExtension(fileName).ToLowerInvariant() switch
        {
            ".png" => "image/png",
            ".webp" => "image/webp",
            _ => "image/jpeg",
        };

    private static string VideoContentTypeFor(string fileName) =>
        Path.GetExtension(fileName).ToLowerInvariant() switch
        {
            ".mov" => "video/quicktime",
            ".m4v" => "video/x-m4v",
            _ => "video/mp4",
        };
}

public sealed record HealthResponse(string Status, string Db);

public sealed class ApiException : Exception
{
    public ApiException(HttpStatusCode statusCode, string body)
        : base(BuildMessage(statusCode, body))
    {
        StatusCode = statusCode;
        (ErrorCode, ServerMessage) = ParseError(body);
    }

    public HttpStatusCode StatusCode { get; }

    public string? ErrorCode { get; }

    public string? ServerMessage { get; }

    private static string BuildMessage(HttpStatusCode statusCode, string body)
    {
        var (_, message) = ParseError(body);
        return $"API returned {(int)statusCode} {statusCode}: {message ?? body}";
    }

    private static (string? Code, string? Message) ParseError(string body)
    {
        try
        {
            using var document = JsonDocument.Parse(body);
            if (document.RootElement.TryGetProperty("error", out var error))
            {
                var code = error.TryGetProperty("code", out var codeElement)
                    ? codeElement.GetString()
                    : null;
                var message = error.TryGetProperty("message", out var messageElement)
                    ? messageElement.GetString()
                    : null;
                return (code, message);
            }
        }
        catch (JsonException)
        {
        }
        return (null, null);
    }
}
