package com.imaginestudio.app.data

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class ImageGeneratorClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(240, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun generateWithCloudflare(
        workerUrl: String,
        appSecret: String,
        prompt: String,
        width: Int,
        height: Int,
        seed: Long?
    ): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUrl = workerUrl.trim()
            require(cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://")) {
                "Settings me apna Cloudflare Worker URL paste karein (https://...workers.dev)"
            }

            val payload = JSONObject().apply {
                put("prompt", prompt)
                put("width", width)
                put("height", height)
                if (seed != null && seed >= 0) put("seed", seed)
            }

            val request = Request.Builder()
                .url(cleanUrl)
                .addHeader("Content-Type", "application/json")
                .addHeader("X-App-Secret", appSecret.trim())
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val bodyBytes = response.body?.bytes() ?: ByteArray(0)
                if (!response.isSuccessful) {
                    val errText = bodyBytes.decodeToString().take(300)
                    throw IOException("Cloudflare Error (${response.code}): $errText")
                }

                val contentType = response.header("Content-Type").orEmpty()
                if (contentType.contains("application/json", ignoreCase = true)) {
                    val json = JSONObject(bodyBytes.decodeToString())
                    val b64 = json.optString("image")
                    require(b64.isNotEmpty()) { "Worker returned JSON without image field." }
                    Base64.decode(b64, Base64.DEFAULT)
                } else {
                    require(bodyBytes.isNotEmpty()) { "Empty image response from Cloudflare Worker." }
                    bodyBytes
                }
            }
        }
    }

    suspend fun generateWithKaggleForge(
        tunnelUrl: String,
        prompt: String,
        negativePrompt: String,
        width: Int,
        height: Int,
        steps: Int,
        cfgScale: Float,
        seed: Long?
    ): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching {
            val base = tunnelUrl.trim().trimEnd('/')
            require(base.startsWith("http://") || base.startsWith("https://")) {
                "Settings me active Kaggle Tunnel URL paste karein (https://...trycloudflare.com)"
            }

            val payload = JSONObject().apply {
                put("prompt", prompt)
                put("negative_prompt", negativePrompt)
                put("width", width)
                put("height", height)
                put("steps", steps)
                put("cfg_scale", cfgScale.toDouble())
                put("seed", seed ?: -1L)
                put("sampler_name", "Euler a")
            }

            val request = Request.Builder()
                .url("$base/sdapi/v1/txt2img")
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IOException("Kaggle API Error (${response.code}): ${bodyStr.take(300)}")
                }
                val json = JSONObject(bodyStr)
                val images = json.optJSONArray("images")
                require(images != null && images.length() > 0) {
                    "Kaggle Forge ne koi image return nahi ki."
                }
                val rawB64 = images.getString(0).substringAfter(",")
                Base64.decode(rawB64, Base64.DEFAULT)
            }
        }
    }

    suspend fun upscaleWithKaggleForge(
        tunnelUrl: String,
        imageBytes: ByteArray,
        scaleFactor: Int = 2
    ): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching {
            val base = tunnelUrl.trim().trimEnd('/')
            require(base.startsWith("http://") || base.startsWith("https://")) {
                "4K Upscale ke liye Kaggle Tunnel URL active hona zaroori hai."
            }

            val b64Input = Base64.encodeToString(imageBytes, Base64.NO_WRAP)
            val payload = JSONObject().apply {
                put("resize_mode", 0)
                put("upscaling_resize", scaleFactor)
                put("upscaler_1", "R-ESRGAN 4x+")
                put("image", b64Input)
            }

            val request = Request.Builder()
                .url("$base/sdapi/v1/extra-single-image")
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IOException("Upscale Error (${response.code}): ${bodyStr.take(300)}")
                }
                val json = JSONObject(bodyStr)
                val outB64 = json.optString("image").substringAfter(",")
                require(outB64.isNotEmpty()) { "Upscaler ne blank image return ki." }
                Base64.decode(outB64, Base64.DEFAULT)
            }
        }
    }

    suspend fun pingUrl(url: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = url.trim()
            require(clean.startsWith("http://") || clean.startsWith("https://")) {
                "Valid https:// URL daalein"
            }
            val request = Request.Builder().url(clean).get().build()
            client.newCall(request).execute().use { response ->
                "Connected (HTTP ${response.code})"
            }
        }
    }
}
