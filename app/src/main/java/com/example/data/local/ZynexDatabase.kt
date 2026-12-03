package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [ConversationEntity::class, MessageEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class ZynexDatabase : RoomDatabase() {
  abstract fun chatDao(): ChatDao

  companion object {
    @Volatile
    private var INSTANCE: ZynexDatabase? = null

    fun getInstance(context: Context): ZynexDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          ZynexDatabase::class.java,
          "zynex_local_chat.db",
        ).build().also { INSTANCE = it }
      }
    }
  }
}
