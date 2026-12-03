package com.example.data.local

import kotlinx.coroutines.flow.Flow

class ChatHistoryRepository(private val chatDao: ChatDao) {

  fun observeConversations(): Flow<List<ConversationEntity>> = chatDao.observeConversations()

  fun observeMessages(conversationId: Long): Flow<List<MessageEntity>> =
    chatDao.observeMessages(conversationId)

  suspend fun getMessagesSnapshot(conversationId: Long): List<MessageEntity> =
    chatDao.getMessagesSnapshot(conversationId)

  suspend fun createConversation(firstPrompt: String): Long {
    val cleanTitle = firstPrompt.trim().replace("\n", " ").take(48).ifBlank { "New Chat" }
    val now = System.currentTimeMillis()
    return chatDao.insertConversation(
      ConversationEntity(
        title = cleanTitle,
        preview = cleanTitle,
        createdAt = now,
        updatedAt = now,
        messageCount = 0,
      ),
    )
  }

  suspend fun addMessage(
    conversationId: Long,
    role: String,
    content: String,
    imageUri: String? = null,
  ): Long {
    val now = System.currentTimeMillis()
    val id = chatDao.insertMessage(
      MessageEntity(
        conversationId = conversationId,
        role = role,
        content = content,
        imageUri = imageUri,
        createdAt = now,
      ),
    )
    val count = chatDao.getMessagesSnapshot(conversationId).size
    val preview = content.trim().replace("\n", " ").take(80)
    chatDao.updateConversationMeta(
      conversationId = conversationId,
      preview = preview,
      updatedAt = now,
      messageCount = count,
    )
    return id
  }

  suspend fun removeMessage(conversationId: Long, messageId: Long) {
    chatDao.deleteMessageById(messageId)
    val remaining = chatDao.getMessagesSnapshot(conversationId)
    val preview = remaining.lastOrNull()?.content?.trim()?.replace("\n", " ")?.take(80).orEmpty()
    chatDao.updateConversationMeta(
      conversationId = conversationId,
      preview = preview,
      updatedAt = System.currentTimeMillis(),
      messageCount = remaining.size,
    )
  }

  suspend fun deleteConversation(conversationId: Long) {
    chatDao.deleteConversationById(conversationId)
  }

  suspend fun clearAllHistory() {
    chatDao.clearAllConversations()
  }
}
