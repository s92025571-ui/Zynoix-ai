package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ChatHistoryRepository
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.data.network.ConnectivityChecker
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.remote.GeminiError
import com.example.data.remote.GeminiRepository
import com.example.data.remote.GeminiResult
import com.example.utils.ImageErrorReason
import com.example.utils.ImageStorageUtils
import com.example.utils.PreparedImageResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AttachedChatImage(
  val uri: Uri,
  val base64: String,
  val mimeType: String,
  val previewBitmap: Bitmap,
)

data class ChatUiState(
  val activeConversationId: Long? = null,
  val inputText: String = "",
  val attachedImage: AttachedChatImage? = null,
  val isSending: Boolean = false,
  val isOffline: Boolean = false,
  val error: GeminiError? = null,
  val imageAttachmentError: ImageErrorReason? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModel(
  private val chatHistoryRepository: ChatHistoryRepository,
  private val geminiRepository: GeminiRepository,
  private val preferencesRepository: UserPreferencesRepository,
  private val connectivityChecker: ConnectivityChecker,
) : ViewModel() {

  private val _uiState = MutableStateFlow(ChatUiState())
  val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

  private val activeConversationIdFlow = MutableStateFlow<Long?>(null)

  val conversations: StateFlow<List<ConversationEntity>> = chatHistoryRepository.observeConversations()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val messages: StateFlow<List<MessageEntity>> = activeConversationIdFlow
    .flatMapLatest { id ->
      if (id == null || id <= 0L) flowOf(emptyList())
      else chatHistoryRepository.observeMessages(id)
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  fun openConversation(conversationId: Long) {
    val validId = if (conversationId > 0L) conversationId else null
    activeConversationIdFlow.value = validId
    _uiState.update {
      it.copy(
        activeConversationId = validId,
        error = null,
        isOffline = false,
      )
    }
  }

  fun startNewChat() {
    activeConversationIdFlow.value = null
    _uiState.update {
      ChatUiState()
    }
  }

  fun onInputChanged(text: String) {
    _uiState.update { it.copy(inputText = text, error = null) }
  }

  fun appendRecognizedSpeech(spokenText: String) {
    if (spokenText.isBlank()) return
    _uiState.update { current ->
      val combined = if (current.inputText.isBlank()) spokenText.trim()
      else "${current.inputText.trimEnd()} ${spokenText.trim()}"
      current.copy(inputText = combined, error = null)
    }
  }

  fun attachImage(context: Context, uri: Uri) {
    viewModelScope.launch {
      _uiState.update { it.copy(imageAttachmentError = null) }
      when (val prepared = ImageStorageUtils.prepareImageForGemini(context, uri)) {
        is PreparedImageResult.Success -> {
          _uiState.update {
            it.copy(
              attachedImage = AttachedChatImage(
                uri = uri,
                base64 = prepared.base64,
                mimeType = prepared.mimeType,
                previewBitmap = prepared.previewBitmap,
              ),
              imageAttachmentError = null,
            )
          }
        }
        is PreparedImageResult.Error -> {
          _uiState.update { it.copy(imageAttachmentError = prepared.reason) }
        }
      }
    }
  }

  fun removeAttachedImage() {
    _uiState.update { it.copy(attachedImage = null, imageAttachmentError = null) }
  }

  fun sendMessage() {
    val current = _uiState.value
    val text = current.inputText.trim()
    val image = current.attachedImage
    if (text.isEmpty() && image == null) return
    if (current.isSending) return

    if (!connectivityChecker.isOnline()) {
      _uiState.update { it.copy(isOffline = true, error = GeminiError.NoInternet) }
      return
    }

    viewModelScope.launch {
      _uiState.update { it.copy(isSending = true, isOffline = false, error = null) }
      val promptForTitle = text.ifBlank { "Image analysis" }
      val convId = current.activeConversationId ?: chatHistoryRepository.createConversation(promptForTitle).also {
        activeConversationIdFlow.value = it
        _uiState.update { state -> state.copy(activeConversationId = it) }
      }

      val historySnapshot = chatHistoryRepository.getMessagesSnapshot(convId)
      chatHistoryRepository.addMessage(
        conversationId = convId,
        role = "user",
        content = text.ifBlank { "Analyze attached image" },
        imageUri = image?.uri?.toString(),
      )

      _uiState.update { it.copy(inputText = "", attachedImage = null) }

      val model = preferencesRepository.preferredChatModel.first()
      when (
        val res = geminiRepository.sendChatMessage(
          history = historySnapshot,
          newUserText = text,
          attachedImageBase64 = image?.base64,
          attachedImageMime = image?.mimeType,
          modelOverride = model,
        )
      ) {
        is GeminiResult.Success -> {
          chatHistoryRepository.addMessage(
            conversationId = convId,
            role = "model",
            content = res.data,
          )
          _uiState.update { it.copy(isSending = false) }
        }
        is GeminiResult.Failure -> {
          _uiState.update {
            it.copy(
              isSending = false,
              isOffline = res.error == GeminiError.NoInternet,
              error = res.error,
            )
          }
        }
      }
    }
  }

  fun regenerateLastResponse(context: Context) {
    val convId = _uiState.value.activeConversationId ?: return
    if (_uiState.value.isSending) return
    if (!connectivityChecker.isOnline()) {
      _uiState.update { it.copy(isOffline = true, error = GeminiError.NoInternet) }
      return
    }

    viewModelScope.launch {
      val snapshot = chatHistoryRepository.getMessagesSnapshot(convId)
      if (snapshot.isEmpty()) return@launch

      val lastMsg = snapshot.last()
      if (lastMsg.role == "model") {
        chatHistoryRepository.removeMessage(convId, lastMsg.id)
      }

      val updatedSnapshot = chatHistoryRepository.getMessagesSnapshot(convId)
      val lastUser = updatedSnapshot.lastOrNull { it.role == "user" } ?: return@launch
      val priorHistory = updatedSnapshot.dropLast(1)

      _uiState.update { it.copy(isSending = true, isOffline = false, error = null) }

      var imageB64: String? = null
      var imageMime: String? = null
      lastUser.imageUri?.let { uriStr ->
        runCatching { Uri.parse(uriStr) }.getOrNull()?.let { uri ->
          when (val prep = ImageStorageUtils.prepareImageForGemini(context, uri)) {
            is PreparedImageResult.Success -> {
              imageB64 = prep.base64
              imageMime = prep.mimeType
            }
            is PreparedImageResult.Error -> Unit
          }
        }
      }

      val model = preferencesRepository.preferredChatModel.first()
      when (
        val res = geminiRepository.sendChatMessage(
          history = priorHistory,
          newUserText = lastUser.content,
          attachedImageBase64 = imageB64,
          attachedImageMime = imageMime,
          modelOverride = model,
        )
      ) {
        is GeminiResult.Success -> {
          chatHistoryRepository.addMessage(
            conversationId = convId,
            role = "model",
            content = res.data,
          )
          _uiState.update { it.copy(isSending = false) }
        }
        is GeminiResult.Failure -> {
          _uiState.update {
            it.copy(
              isSending = false,
              isOffline = res.error == GeminiError.NoInternet,
              error = res.error,
            )
          }
        }
      }
    }
  }

  fun deleteConversation(conversationId: Long) {
    viewModelScope.launch {
      chatHistoryRepository.deleteConversation(conversationId)
      if (_uiState.value.activeConversationId == conversationId) {
        startNewChat()
      }
    }
  }

  fun clearAllHistory() {
    viewModelScope.launch {
      chatHistoryRepository.clearAllHistory()
      startNewChat()
    }
  }

  fun dismissError() {
    _uiState.update { it.copy(error = null, isOffline = false, imageAttachmentError = null) }
  }

  class Factory(
    private val chatHistoryRepository: ChatHistoryRepository,
    private val geminiRepository: GeminiRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val connectivityChecker: ConnectivityChecker,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return ChatViewModel(
        chatHistoryRepository,
        geminiRepository,
        preferencesRepository,
        connectivityChecker,
      ) as T
    }
  }
}
