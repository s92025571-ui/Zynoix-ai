package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.network.ConnectivityChecker
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.remote.GeminiError
import com.example.data.remote.GeminiRepository
import com.example.data.remote.GeminiResult
import com.example.utils.ImageErrorReason
import com.example.utils.ImageStorageUtils
import com.example.utils.PreparedImageResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ImageUploadUiState(
  val previewBitmap: Bitmap? = null,
  val base64Image: String? = null,
  val mimeType: String? = null,
  val questionInput: String = "",
  val analysisResult: String? = null,
  val isAnalyzing: Boolean = false,
  val isOffline: Boolean = false,
  val imageLoadError: ImageErrorReason? = null,
  val apiError: GeminiError? = null,
)

class ImageUploadViewModel(
  private val geminiRepository: GeminiRepository,
  private val preferencesRepository: UserPreferencesRepository,
  private val connectivityChecker: ConnectivityChecker,
) : ViewModel() {

  private val _uiState = MutableStateFlow(ImageUploadUiState())
  val uiState: StateFlow<ImageUploadUiState> = _uiState.asStateFlow()

  fun onImagePicked(context: Context, uri: Uri) {
    viewModelScope.launch {
      _uiState.update { it.copy(imageLoadError = null, apiError = null, analysisResult = null) }
      when (val prepared = ImageStorageUtils.prepareImageForGemini(context, uri)) {
        is PreparedImageResult.Success -> {
          _uiState.update {
            it.copy(
              previewBitmap = prepared.previewBitmap,
              base64Image = prepared.base64,
              mimeType = prepared.mimeType,
              imageLoadError = null,
            )
          }
        }
        is PreparedImageResult.Error -> {
          _uiState.update {
            it.copy(
              previewBitmap = null,
              base64Image = null,
              mimeType = null,
              imageLoadError = prepared.reason,
            )
          }
        }
      }
    }
  }

  fun removeImage() {
    _uiState.update { ImageUploadUiState() }
  }

  fun onQuestionChanged(value: String) {
    _uiState.update { it.copy(questionInput = value, apiError = null) }
  }

  fun analyzeFullImage() {
    runVisionRequest(
      prompt = "Provide a clear, structured, comprehensive visual analysis of this image: main subject, visible text, details, context, and key takeaways.",
    )
  }

  fun askQuestionAboutImage() {
    val q = _uiState.value.questionInput.trim()
    if (q.isEmpty()) return
    runVisionRequest(prompt = q)
  }

  private fun runVisionRequest(prompt: String) {
    val state = _uiState.value
    val b64 = state.base64Image ?: return
    val mime = state.mimeType ?: return
    if (state.isAnalyzing) return

    if (!connectivityChecker.isOnline()) {
      _uiState.update { it.copy(isOffline = true, apiError = GeminiError.NoInternet) }
      return
    }

    viewModelScope.launch {
      _uiState.update { it.copy(isAnalyzing = true, isOffline = false, apiError = null) }
      val model = preferencesRepository.preferredChatModel.first()
      when (
        val res = geminiRepository.analyzeImage(
          imageBase64 = b64,
          mimeType = mime,
          question = prompt,
          modelOverride = model,
        )
      ) {
        is GeminiResult.Success -> {
          _uiState.update {
            it.copy(
              isAnalyzing = false,
              analysisResult = res.data,
            )
          }
        }
        is GeminiResult.Failure -> {
          _uiState.update {
            it.copy(
              isAnalyzing = false,
              isOffline = res.error == GeminiError.NoInternet,
              apiError = res.error,
            )
          }
        }
      }
    }
  }

  class Factory(
    private val geminiRepository: GeminiRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val connectivityChecker: ConnectivityChecker,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return ImageUploadViewModel(geminiRepository, preferencesRepository, connectivityChecker) as T
    }
  }
}
