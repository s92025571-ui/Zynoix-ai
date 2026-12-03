package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ChatHistoryRepository
import com.example.data.preferences.UserPreferencesRepository
import com.example.localization.AppLanguage
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
  private val preferencesRepository: UserPreferencesRepository,
  private val chatHistoryRepository: ChatHistoryRepository,
) : ViewModel() {

  val selectedLanguage: StateFlow<AppLanguage> = preferencesRepository.selectedLanguage
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppLanguage.ENGLISH)

  val maskedApiKey: StateFlow<String?> = preferencesRepository.maskedApiKey
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  fun setLanguage(language: AppLanguage) {
    viewModelScope.launch {
      preferencesRepository.setLanguage(language)
    }
  }

  fun clearAllChatHistory() {
    viewModelScope.launch {
      chatHistoryRepository.clearAllHistory()
    }
  }

  class Factory(
    private val preferencesRepository: UserPreferencesRepository,
    private val chatHistoryRepository: ChatHistoryRepository,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return SettingsViewModel(preferencesRepository, chatHistoryRepository) as T
    }
  }
}
