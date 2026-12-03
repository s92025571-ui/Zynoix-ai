package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.network.ConnectivityChecker
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.remote.GeminiError
import com.example.data.remote.GeminiRepository
import com.example.data.remote.GeminiResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ApiKeyUiState(
  val keyInput: String = "",
  val isKeyVisible: Boolean = false,
  val isVerifying: Boolean = false,
  val isOfflineError: Boolean = false,
  val error: GeminiError? = null,
  val emptyInputError: Boolean = false,
  val verificationSuccessModel: String? = null,
  val keyDeleted: Boolean = false,
)

class ApiKeyViewModel(
  private val geminiRepository: GeminiRepository,
  private val preferencesRepository: UserPreferencesRepository,
  private val connectivityChecker: ConnectivityChecker,
) : ViewModel() {

  private val _uiState = MutableStateFlow(ApiKeyUiState())
  val uiState: StateFlow<ApiKeyUiState> = _uiState.asStateFlow()

  val maskedKey: StateFlow<String?> = preferencesRepository.maskedApiKey
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  val preferredModel: StateFlow<String> = preferencesRepository.preferredChatModel
    .stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      UserPreferencesRepository.DEFAULT_CHAT_MODEL,
    )

  fun onKeyInputChanged(value: String) {
    _uiState.update {
      it.copy(
        keyInput = value,
        emptyInputError = false,
        error = null,
        isOfflineError = false,
      )
    }
  }

  fun toggleKeyVisibility() {
    _uiState.update { it.copy(isKeyVisible = !it.isKeyVisible) }
  }

  fun verifyAndSaveKey(onSuccess: () -> Unit) {
    val raw = _uiState.value.keyInput.trim()
    if (raw.isEmpty()) {
      _uiState.update { it.copy(emptyInputError = true, error = null) }
      return
    }
    if (!connectivityChecker.isOnline()) {
      _uiState.update { it.copy(isOfflineError = true, error = null) }
      return
    }

    viewModelScope.launch {
      _uiState.update {
        it.copy(
          isVerifying = true,
          error = null,
          isOfflineError = false,
          verificationSuccessModel = null,
        )
      }
      when (val res = geminiRepository.verifyAndSaveApiKey(raw)) {
        is GeminiResult.Success -> {
          _uiState.update {
            it.copy(
              isVerifying = false,
              keyInput = "",
              isKeyVisible = false,
              verificationSuccessModel = res.data.chatModel,
              keyDeleted = false,
            )
          }
          onSuccess()
        }
        is GeminiResult.Failure -> {
          _uiState.update {
            it.copy(
              isVerifying = false,
              isOfflineError = res.error == GeminiError.NoInternet,
              error = res.error,
            )
          }
        }
      }
    }
  }

  fun reverifyStoredKey() {
    if (!connectivityChecker.isOnline()) {
      _uiState.update { it.copy(isOfflineError = true, error = null) }
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isVerifying = true, error = null, isOfflineError = false) }
      when (val res = geminiRepository.refreshAvailableModels()) {
        is GeminiResult.Success -> {
          _uiState.update {
            it.copy(
              isVerifying = false,
              verificationSuccessModel = res.data.chatModel,
            )
          }
        }
        is GeminiResult.Failure -> {
          _uiState.update {
            it.copy(
              isVerifying = false,
              isOfflineError = res.error == GeminiError.NoInternet,
              error = res.error,
            )
          }
        }
      }
    }
  }

  fun deleteKey(onDeleted: () -> Unit = {}) {
    viewModelScope.launch {
      preferencesRepository.clearApiKey()
      _uiState.update {
        ApiKeyUiState(keyDeleted = true)
      }
      onDeleted()
    }
  }

  fun clearMessages() {
    _uiState.update { it.copy(error = null, isOfflineError = false, verificationSuccessModel = null) }
  }

  class Factory(
    private val geminiRepository: GeminiRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val connectivityChecker: ConnectivityChecker,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return ApiKeyViewModel(geminiRepository, preferencesRepository, connectivityChecker) as T
    }
  }
}
