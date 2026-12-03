package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.network.ConnectivityChecker
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.remote.GeminiError
import com.example.data.remote.GeminiRepository
import com.example.data.remote.GeminiResult
import com.example.utils.ImageStorageUtils
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ImageStyleOption(val id: String, val label: String, val promptDirective: String) {
  REALISTIC("realistic", "Realistic / Photographic", "photorealistic photography, sharp natural lighting, 8k detail"),
  RENDER_3D("3d_render", "3D Render", "high-end 3D octane render, volumetric lighting, smooth materials"),
  ANIME("anime", "Anime", "clean modern anime illustration, expressive shading, vibrant palette"),
  CARTOON("cartoon", "Cartoon", "stylized bold cartoon artwork, clean outlines, expressive color"),
  CINEMATIC("cinematic", "Cinematic", "cinematic film still, anamorphic depth of field, dramatic atmosphere"),
  FANTASY("fantasy", "Fantasy", "epic fantasy concept art, magical glowing atmosphere, intricate detail"),
  DIGITAL_ART("digital_art", "Digital Art", "sleek modern digital art, crisp brushwork, dynamic composition"),
  LOGO_DESIGN("logo", "Logo Design", "minimalist vector logo design, clean geometric shapes, high contrast"),
  PORTRAIT("portrait", "Portrait", "studio portrait framing, balanced rim lighting, sharp facial focus"),
  YOUTUBE_THUMBNAIL("youtube_thumb", "YouTube Thumbnail", "high-impact eye-catching YouTube thumbnail composition, bold contrast"),
}

enum class ImageAspectRatioOption(val apiValue: String, val label: String) {
  SQUARE("1:1", "1:1 Square"),
  PORTRAIT_9_16("9:16", "9:16 Portrait"),
  LANDSCAPE_16_9("16:9", "16:9 Landscape"),
  PORTRAIT_4_5("4:5", "4:5 Portrait"),
}

sealed class ImageGenAvailability {
  data object Checking : ImageGenAvailability()
  data class Available(val modelName: String, val supportsAspectRatio: Boolean) : ImageGenAvailability()
  data class Unavailable(val reason: String? = null) : ImageGenAvailability()
}

data class GeneratedImageItem(
  val id: String = UUID.randomUUID().toString(),
  val prompt: String,
  val styleLabel: String,
  val aspectRatio: String,
  val bitmap: Bitmap,
  val isSavedToGallery: Boolean = false,
  val isSaving: Boolean = false,
)

data class ImageStudioUiState(
  val prompt: String = "",
  val selectedStyle: ImageStyleOption = ImageStyleOption.REALISTIC,
  val selectedAspectRatio: ImageAspectRatioOption = ImageAspectRatioOption.SQUARE,
  val selectedQuantity: Int = 1,
  val availability: ImageGenAvailability = ImageGenAvailability.Checking,
  val isGenerating: Boolean = false,
  val isOffline: Boolean = false,
  val error: GeminiError? = null,
  val emptyPromptError: Boolean = false,
  val generatedImages: List<GeneratedImageItem> = emptyList(),
  val saveFeedbackSuccess: Boolean? = null,
)

class ImageStudioViewModel(
  private val geminiRepository: GeminiRepository,
  private val preferencesRepository: UserPreferencesRepository,
  private val connectivityChecker: ConnectivityChecker,
) : ViewModel() {

  private val _uiState = MutableStateFlow(ImageStudioUiState())
  val uiState: StateFlow<ImageStudioUiState> = _uiState.asStateFlow()

  init {
    checkFreeImageModelAvailability()
  }

  fun checkFreeImageModelAvailability() {
    viewModelScope.launch {
      if (!connectivityChecker.isOnline()) {
        val cachedModel = preferencesRepository.imageGenModel.first()
        _uiState.update {
          it.copy(
            isOffline = true,
            availability = if (cachedModel != null) {
              ImageGenAvailability.Available(cachedModel, cachedModel.contains("2.5"))
            } else {
              ImageGenAvailability.Unavailable(null)
            },
          )
        }
        return@launch
      }

      _uiState.update { it.copy(availability = ImageGenAvailability.Checking, isOffline = false, error = null) }
      when (val res = geminiRepository.refreshAvailableModels()) {
        is GeminiResult.Success -> {
          val model = res.data.imageGenModel
          _uiState.update {
            if (model != null) {
              val supportsAspect = res.data.supportsAspectRatioConfig
              val adjustedAspect = if (supportsAspect) it.selectedAspectRatio else ImageAspectRatioOption.SQUARE
              it.copy(
                availability = ImageGenAvailability.Available(model, supportsAspect),
                selectedAspectRatio = adjustedAspect,
              )
            } else {
              it.copy(availability = ImageGenAvailability.Unavailable(null))
            }
          }
        }
        is GeminiResult.Failure -> {
          _uiState.update {
            it.copy(
              isOffline = res.error == GeminiError.NoInternet,
              error = res.error,
              availability = ImageGenAvailability.Unavailable(null),
            )
          }
        }
      }
    }
  }

  fun onPromptChanged(value: String) {
    _uiState.update { it.copy(prompt = value, emptyPromptError = false, error = null) }
  }

  fun onStyleSelected(style: ImageStyleOption) {
    _uiState.update { it.copy(selectedStyle = style) }
  }

  fun onAspectRatioSelected(ratio: ImageAspectRatioOption) {
    val avail = _uiState.value.availability
    if (avail is ImageGenAvailability.Available && !avail.supportsAspectRatio && ratio != ImageAspectRatioOption.SQUARE) {
      return
    }
    _uiState.update { it.copy(selectedAspectRatio = ratio) }
  }

  fun onQuantitySelected(qty: Int) {
    _uiState.update { it.copy(selectedQuantity = qty.coerceIn(1, 4)) }
  }

  fun generateImages() {
    val state = _uiState.value
    val avail = state.availability
    if (avail !is ImageGenAvailability.Available) return

    val trimmed = state.prompt.trim()
    if (trimmed.isEmpty()) {
      _uiState.update { it.copy(emptyPromptError = true) }
      return
    }
    if (!connectivityChecker.isOnline()) {
      _uiState.update { it.copy(isOffline = true, error = GeminiError.NoInternet) }
      return
    }

    val fullPrompt = "$trimmed, style: ${state.selectedStyle.promptDirective}"
    val ratioParam = if (avail.supportsAspectRatio) state.selectedAspectRatio.apiValue else null

    viewModelScope.launch {
      _uiState.update { it.copy(isGenerating = true, isOffline = false, error = null) }
      val newItems = mutableListOf<GeneratedImageItem>()
      var lastFailure: GeminiError? = null

      for (i in 0 until state.selectedQuantity) {
        when (
          val res = geminiRepository.generateImageWithFreeModel(
            model = avail.modelName,
            prompt = fullPrompt,
            aspectRatio = ratioParam,
          )
        ) {
          is GeminiResult.Success -> {
            val bmp = ImageStorageUtils.decodeBase64Bitmap(res.data.base64Data)
            if (bmp != null) {
              newItems.add(
                GeneratedImageItem(
                  prompt = trimmed,
                  styleLabel = state.selectedStyle.label,
                  aspectRatio = if (avail.supportsAspectRatio) state.selectedAspectRatio.apiValue else "1:1",
                  bitmap = bmp,
                ),
              )
            }
          }
          is GeminiResult.Failure -> {
            lastFailure = res.error
            break
          }
        }
      }

      _uiState.update { current ->
        val updatedAvailability = if (lastFailure is GeminiError.ImageGenUnavailable) {
          ImageGenAvailability.Unavailable(lastFailure.reason)
        } else {
          current.availability
        }
        current.copy(
          isGenerating = false,
          availability = updatedAvailability,
          isOffline = lastFailure == GeminiError.NoInternet,
          error = if (newItems.isEmpty()) lastFailure else null,
          generatedImages = newItems + current.generatedImages,
        )
      }
    }
  }

  fun downloadImage(context: Context, itemId: String) {
    val target = _uiState.value.generatedImages.firstOrNull { it.id == itemId } ?: return
    if (target.isSaving || target.isSavedToGallery) return

    viewModelScope.launch {
      _uiState.update { state ->
        state.copy(
          generatedImages = state.generatedImages.map {
            if (it.id == itemId) it.copy(isSaving = true) else it
          },
          saveFeedbackSuccess = null,
        )
      }
      val uri = ImageStorageUtils.saveBitmapToGallery(context, target.bitmap)
      _uiState.update { state ->
        state.copy(
          generatedImages = state.generatedImages.map {
            if (it.id == itemId) it.copy(isSaving = false, isSavedToGallery = uri != null) else it
          },
          saveFeedbackSuccess = uri != null,
        )
      }
    }
  }

  fun clearSaveFeedback() {
    _uiState.update { it.copy(saveFeedbackSuccess = null) }
  }

  class Factory(
    private val geminiRepository: GeminiRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val connectivityChecker: ConnectivityChecker,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return ImageStudioViewModel(geminiRepository, preferencesRepository, connectivityChecker) as T
    }
  }
}
