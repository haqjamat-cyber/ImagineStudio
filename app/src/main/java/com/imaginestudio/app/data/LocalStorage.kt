package com.imaginestudio.app.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.imaginestudio.app.model.AppSettings
import com.imaginestudio.app.model.EngineType
import com.imaginestudio.app.model.GeneratedImageItem
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

class LocalStorage(private val context: Context) {

    private val prefs = context.getSharedPreferences("imagine_studio_prefs", Context.MODE_PRIVATE)
    private val genDir: File = File(context.filesDir, "generations").apply { mkdirs() }
    private val historyFile: File = File(context.filesDir, "history.json")

    fun loadSettings(): AppSettings {
        val engineName = prefs.getString("active_engine", EngineType.CLOUDFLARE.name)
        val engine = runCatching { EngineType.valueOf(engineName ?: EngineType.CLOUDFLARE.name) }
            .getOrDefault(EngineType.CLOUDFLARE)
        return AppSettings(
            cloudflareWorkerUrl = prefs.getString("cf_url", "") ?: "",
            cloudflareAppSecret = prefs.getString("cf_secret", "apna-secret-code-123") ?: "apna-secret-code-123",
            kaggleTunnelUrl = prefs.getString("kaggle_url", "") ?: "",
            activeEngine = engine,
            isDarkTheme = prefs.getBoolean("is_dark_theme", true)
        )
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit()
            .putString("cf_url", settings.cloudflareWorkerUrl.trim())
            .putString("cf_secret", settings.cloudflareAppSecret.trim())
            .putString("kaggle_url", settings.kaggleTunnelUrl.trim())
            .putString("active_engine", settings.activeEngine.name)
            .putBoolean("is_dark_theme", settings.isDarkTheme)
            .apply()
    }

    fun saveGeneratedImage(
        imageBytes: ByteArray,
        prompt: String,
        styleLabel: String,
        width: Int,
        height: Int,
        seed: Long,
        engine: EngineType
    ): GeneratedImageItem {
        val id = "img_${System.currentTimeMillis()}"
        val file = File(genDir, "$id.png")
        FileOutputStream(file).use { it.write(imageBytes) }

        val item = GeneratedImageItem(
            id = id,
            filePath = file.absolutePath,
            prompt = prompt,
            styleLabel = styleLabel,
            width = width,
            height = height,
            seed = seed,
            engine = engine,
            timestamp = System.currentTimeMillis()
        )
        val current = loadHistory().toMutableList()
        current.add(0, item)
        writeHistory(current)
        return item
    }

    fun loadHistory(): List<GeneratedImageItem> {
        if (!historyFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(historyFile.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val path = obj.getString("filePath")
                    if (File(path).exists()) {
                        add(
                            GeneratedImageItem(
                                id = obj.getString("id"),
                                filePath = path,
                                prompt = obj.getString("prompt"),
                                styleLabel = obj.optString("styleLabel", "Raw"),
                                width = obj.optInt("width", 1024),
                                height = obj.optInt("height", 1024),
                                seed = obj.optLong("seed", -1L),
                                engine = runCatching {
                                    EngineType.valueOf(obj.optString("engine", EngineType.CLOUDFLARE.name))
                                }.getOrDefault(EngineType.CLOUDFLARE),
                                timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun deleteHistoryItem(item: GeneratedImageItem): List<GeneratedImageItem> {
        runCatching { File(item.filePath).delete() }
        val updated = loadHistory().filterNot { it.id == item.id }
        writeHistory(updated)
        return updated
    }

    private fun writeHistory(items: List<GeneratedImageItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("filePath", item.filePath)
                    put("prompt", item.prompt)
                    put("styleLabel", item.styleLabel)
                    put("width", item.width)
                    put("height", item.height)
                    put("seed", item.seed)
                    put("engine", item.engine.name)
                    put("timestamp", item.timestamp)
                }
            )
        }
        historyFile.writeText(arr.toString())
    }

    fun saveToPhoneGallery(item: GeneratedImageItem): Result<String> {
        return runCatching {
            val sourceFile = File(item.filePath)
            require(sourceFile.exists()) { "Image file not found on device." }
            val bytes = sourceFile.readBytes()
            val fileName = "ImagineStudio_${item.id}.png"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/ImagineStudio"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create MediaStore entry.")
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                } ?: error("Could not open output stream.")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Saved to Pictures/ImagineStudio/$fileName"
            } else {
                @Suppress("DEPRECATION")
                val picturesDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    "ImagineStudio"
                ).apply { mkdirs() }
                val dest = File(picturesDir, fileName)
                FileOutputStream(dest).use { it.write(bytes) }
                "Saved to ${dest.absolutePath}"
            }
        }
    }

    fun createShareIntent(item: GeneratedImageItem): Intent {
        val file = File(item.filePath)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Generated with ImagineStudio: ${item.prompt}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
