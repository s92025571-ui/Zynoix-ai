package com.example

import android.app.Application
import com.example.data.local.ChatHistoryRepository
import com.example.data.local.ZynexDatabase
import com.example.data.network.AndroidConnectivityChecker
import com.example.data.network.ConnectivityChecker
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.remote.GeminiApiService
import com.example.data.remote.GeminiRepository
import com.example.firebase.AppCheckInstaller
import com.google.firebase.FirebaseApp

interface AppContainer {
  val preferencesRepository: UserPreferencesRepository
  val chatHistoryRepository: ChatHistoryRepository
  val geminiRepository: GeminiRepository
  val connectivityChecker: ConnectivityChecker
  val isFirebaseConfigured: Boolean
  val appCheckProviderName: String
}

class ZynexApplication : Application(), AppContainer {
  override lateinit var preferencesRepository: UserPreferencesRepository
    private set
  override lateinit var chatHistoryRepository: ChatHistoryRepository
    private set
  override lateinit var geminiRepository: GeminiRepository
    private set
  override lateinit var connectivityChecker: ConnectivityChecker
    private set

  override var isFirebaseConfigured: Boolean = false
    private set

  override val appCheckProviderName: String
    get() = AppCheckInstaller.PROVIDER_NAME

  override fun onCreate() {
    super.onCreate()
    initializeFirebaseSafely()

    preferencesRepository = UserPreferencesRepository(this)
    val db = ZynexDatabase.getInstance(this)
    chatHistoryRepository = ChatHistoryRepository(db.chatDao())
    connectivityChecker = AndroidConnectivityChecker(this)
    geminiRepository = GeminiRepository(
      apiService = GeminiApiService.create(),
      preferencesRepository = preferencesRepository,
      connectivityChecker = connectivityChecker,
    )
  }

  private fun initializeFirebaseSafely() {
    try {
      val app = if (FirebaseApp.getApps(this).isNotEmpty()) {
        FirebaseApp.getInstance()
      } else {
        FirebaseApp.initializeApp(this)
      }
      if (app != null) {
        AppCheckInstaller.install()
        isFirebaseConfigured = true
      } else {
        isFirebaseConfigured = false
      }
    } catch (_: Exception) {
      isFirebaseConfigured = false
    }
  }
}
