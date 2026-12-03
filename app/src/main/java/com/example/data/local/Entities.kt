package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "conversations")
data class ConversationEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val preview: String,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
  val messageCount: Int = 0,
)

@Entity(
  tableName = "messages",
  foreignKeys = [
    ForeignKey(
      entity = ConversationEntity::class,
      parentColumns = ["id"],
      childColumns = ["conversationId"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [Index(value = ["conversationId"])],
)
data class MessageEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val conversationId: Long,
  val role: String, // "user" or "model"
  val content: String,
  val imageUri: String? = null,
  val createdAt: Long = System.currentTimeMillis(),
)
