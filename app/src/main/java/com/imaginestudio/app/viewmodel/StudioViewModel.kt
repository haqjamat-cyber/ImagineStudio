package com.imaginestudio.app.viewmodel

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.imaginestudio.app.data.ImageGeneratorClient
import com.imaginestudio.app.data.LocalStorage
import com.imaginestudio.app.model.AppSettings
import com.imaginestudio.app.model.AspectRatioPreset
import com.imaginestudio.app.model.EngineType
import com.imaginestudio.app.model.GeneratedImageItem
import com.imaginestudio.app.model.Presets
import com.imaginestudio.app.model.StylePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt
import kotlin.random.Random

data class StudioUiState(
    val settings: AppSettings = AppSettings(),
    val prompt: String = "",
    val negativePrompt: String = "blurry, distorted, low quality, extra limbs, watermark, text artifacts",
    val selectedStyle: StylePreset = Presets.styles.first(),
    val selectedRatio: AspectRatioPreset = Presets.aspectRatios.first(),
    val width: Int = 1024,
    val height: Int = 1024,
    val steps: Int = 20,
    val cfgScale: Float = 7.0f,
    val customSeedText: String = "",
    val isGenerating: Boolean = false,
    val isUpscaling: Boolean = false,
    val latestImage: GeneratedImageItem? = null,
    val history: List<GeneratedImageItem> = emptyList(),
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val storage = LocalStorage(application.applicationContext)
    private val apiClient = ImageGeneratorClient()

    private val _uiState = MutableStateFlow(
        StudioUiState(
            settings = storage.loadSettings(),
            history = storage.loadHistory()
        )
    )
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    fun updatePrompt(value: String) {
        _uiState.update { it.copy(prompt = value, errorMessage = null) }
    }

    fun updateNegativePrompt(value: String) {
        _uiState.update { it.copy(negativePrompt = value) }
    }

    fun updateSeedText(value: String) {
        val filtered = value.filter { it.isDigit() }.take(12)
        _uiState.update { it.copy(customSeedText = filtered) }
    }

    fun selectStyle(style: StylePreset) {
        _uiState.update { it.copy(selectedStyle = style) }
    }

    fun selectAspectRatio(preset: AspectRatioPreset) {
        _uiState.update {
            if (preset.id == "custom") {
                it.copy(selectedRatio = preset)
            } else {
                it.copy(selectedRatio = preset, width = preset.width, height = preset.height)
            }
        }
    }

    fun swapDimensions() {
        _uiState.update {
            it.copy(
                selectedRatio = Presets.aspectRatios.last(),
                width = it.height,
                height = it.width
            )
        }
    }

    fun updateCustomWidth(raw: Float) {
        val snapped = snapTo64(raw)
        _uiState.update {
            it.copy(
                selectedRatio = Presets.aspectRatios.last(),
                width = snapped
            )
        }
    }

    fun updateCustomHeight(raw: Float) {
        val snapped = snapTo64(raw)
        _uiState.update {
            it.copy(
                selectedRatio = Presets.aspectRatios.last(),
                height = snapped
            )
        }
    }

    fun updateSteps(value: Int) {
        _uiState.update { it.copy(steps = value.coerceIn(4, 50)) }
    }

    fun updateCfgScale(value: Float) {
        _uiState.update { it.copy(cfgScale = (value * 2).roundToInt() / 2f) }
    }

    fun selectEngine(engine: EngineType) {
        val updated = _uiState.value.settings.copy(activeEngine = engine)
        storage.saveSettings(updated)
        _uiState.update { it.copy(settings = updated, errorMessage = null) }
    }

    fun toggleTheme() {
        val updated = _uiState.value.settings.copy(isDarkTheme = !_uiState.value.settings.isDarkTheme)
        storage.saveSettings(updated)
        _uiState.update { it.copy(settings = updated) }
    }

    fun saveConnectionSettings(cfUrl: String, cfSecret: String, kaggleUrl: String) {
        val updated = _uiState.value.settings.copy(
            cloudflareWorkerUrl = cfUrl.trim(),
            cloudflareAppSecret = cfSecret.trim(),
            kaggleTunnelUrl = kaggleUrl.trim()
        )
        storage.saveSettings(updated)
        _uiState.update {
            it.copy(
                settings = updated,
                statusMessage = "Backend settings saved"
            )
        }
    }

    fun testConnection(url: String) {
        viewModelScope.launch {
            val result = apiClient.pingUrl(url)
            result.onSuccess { msg ->
                _uiState.update { it.copy(statusMessage = msg) }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.message ?: "Connection failed") }
            }
        }
    }

    fun generateImage() {
        val state = _uiState.value
        val basePrompt = state.prompt.trim()
        if (basePrompt.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Pehle image ke liye prompt likhein.") }
            return
        }

        val finalPrompt = if (state.selectedStyle.suffix.isNotEmpty()) {
            "$basePrompt, ${state.selectedStyle.suffix}"
        } else {
            basePrompt
        }

        val usedSeed = state.customSeedText.toLongOrNull() ?: Random.nextLong(1, 999_999_999)

        viewModelScope.launch {
            _uiState.update {
                it.copy(isGenerating = true, errorMessage = null, statusMessage = null)
            }

            val result = when (state.settings.activeEngine) {
                EngineType.CLOUDFLARE -> apiClient.generateWithCloudflare(
                    workerUrl = state.settings.cloudflareWorkerUrl,
                    appSecret = state.settings.cloudflareAppSecret,
                    prompt = finalPrompt,
                    width = state.width,
                    height = state.height,
                    seed = usedSeed
                )
                EngineType.KAGGLE -> apiClient.generateWithKaggleForge(
                    tunnelUrl = state.settings.kaggleTunnelUrl,
                    prompt = finalPrompt,
                    negativePrompt = state.negativePrompt,
                    width = state.width,
                    height = state.height,
                    steps = state.steps,
                    cfgScale = state.cfgScale,
                    seed = usedSeed
                )
            }

            result.onSuccess { bytes ->
                val savedItem = withContext(Dispatchers.IO) {
                    storage.saveGeneratedImage(
                        imageBytes = bytes,
                        prompt = basePrompt,
                        styleLabel = state.selectedStyle.label,
                        width = state.width,
                        height = state.height,
                        seed = usedSeed,
                        engine = state.settings.activeEngine
                    )
                }
                val updatedHistory = withContext(Dispatchers.IO) { storage.loadHistory() }
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        latestImage = savedItem,
                        history = updatedHistory,
                        statusMessage = "Artwork ready (${savedItem.width}×${savedItem.height})"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        errorMessage = err.message ?: "Image generate nahi ho payi."
                    )
                }
            }
        }
    }

    fun upscaleImage(item: GeneratedImageItem, scaleFactor: Int = 2) {
        val kaggleUrl = _uiState.value.settings.kaggleTunnelUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isUpscaling = true, errorMessage = null) }
            val bytes = withContext(Dispatchers.IO) {
                runCatching { File(item.filePath).readBytes() }.getOrNull()
            }
            if (bytes == null) {
                _uiState.update { it.copy(isUpscaling = false, errorMessage = "Source file missing.") }
                return@launch
            }

            val result = apiClient.upscaleWithKaggleForge(
                tunnelUrl = kaggleUrl,
                imageBytes = bytes,
                scaleFactor = scaleFactor
            )

            result.onSuccess { upscaledBytes ->
                val newW = item.width * scaleFactor
                val newH = item.height * scaleFactor
                val saved = withContext(Dispatchers.IO) {
                    storage.saveGeneratedImage(
                        imageBytes = upscaledBytes,
                        prompt = "${item.prompt} [${scaleFactor}x HD]",
                        styleLabel = item.styleLabel,
                        width = newW,
                        height = newH,
                        seed = item.seed,
                        engine = EngineType.KAGGLE
                    )
                }
                val updatedHistory = withContext(Dispatchers.IO) { storage.loadHistory() }
                _uiState.update {
                    it.copy(
                        isUpscaling = false,
                        latestImage = saved,
                        history = updatedHistory,
                        statusMessage = "${scaleFactor}x HD Upscale complete (${newW}×${newH})"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isUpscaling = false,
                        errorMessage = err.message ?: "Upscale fail ho gaya."
                    )
                }
            }
        }
    }

    fun exportToGallery(item: GeneratedImageItem) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) { storage.saveToPhoneGallery(item) }
            res.onSuccess { msg ->
                _uiState.update { it.copy(statusMessage = msg) }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.message ?: "Gallery me save nahi ho paya.") }
            }
        }
    }

    fun createShareIntent(item: GeneratedImageItem): Intent = storage.createShareIntent(item)

    fun deleteItem(item: GeneratedImageItem) {
        viewModelScope.launch {
            val updated = withContext(Dispatchers.IO) { storage.deleteHistoryItem(item) }
            _uiState.update { state ->
                state.copy(
                    history = updated,
                    latestImage = if (state.latestImage?.id == item.id) null else state.latestImage,
                    statusMessage = "Artwork deleted"
                )
            }
        }
    }

    fun reusePromptFromHistory(item: GeneratedImageItem) {
        _uiState.update {
            it.copy(
                prompt = item.prompt,
                width = snapTo64(item.width.toFloat()),
                height = snapTo64(item.height.toFloat()),
                customSeedText = if (item.seed > 0) item.seed.toString() else "",
                statusMessage = "Prompt & size loaded in Create"
            )
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    private fun snapTo64(value: Float): Int {
        val snapped = (value / 64f).roundToInt() * 64
        return snapped.coerceIn(256, 1920)
    }
}
