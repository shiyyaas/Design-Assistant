package com.fashyy.m0

import android.app.ActivityManager
import android.content.Context
import android.os.Build

data class DeviceInfo(
    val manufacturer: String,
    val model: String,
    val android: String,
    val sdk: Int,
    val abis: String,
    val memoryClassMb: Int,
    val maxMemoryMb: Long,
) {
    val banner: String
        get() = "$manufacturer $model · Android $android (API $sdk)"

    companion object {
        fun capture(context: Context): DeviceInfo {
            val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            return DeviceInfo(
                manufacturer = Build.MANUFACTURER,
                model = Build.MODEL,
                android = Build.VERSION.RELEASE,
                sdk = Build.VERSION.SDK_INT,
                abis = Build.SUPPORTED_ABIS.joinToString("|"),
                memoryClassMb = manager.memoryClass,
                maxMemoryMb = Runtime.getRuntime().maxMemory() / (1024 * 1024),
            )
        }
    }
}
