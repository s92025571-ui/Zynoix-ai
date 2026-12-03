package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.security.AndroidKeystoreCryptoEngine
import com.example.data.security.KeystoreCryptoEngine
import com.example.localization.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.zynexDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "zynex_secure_prefs",
)

class UserPreferencesRepository(
  private val context: Context,
  private val cryptoEngine: KeystoreCryptoEngine = AndroidKeystoreCryptoEngine(),
) {
  private object Keys {
    val ENCRYPTED_API_KEY = stringPreferencesKey("encrypted_gemini_api_key")
    val LANGUAGE_CODE = stringPreferencesKey("app_language_code")
    val PREFERRED_CHAT_MODEL = stringPreferencesKey("preferred_chat_model")
    val IMAGE_GEN_MODEL = stringPreferencesKey("image_gen_model")
  }

  val selectedLanguage: Flow<AppLanguage> = context.zynexDataStore.data.map { prefs ->
    AppLanguage.fromCode(prefs[Keys.LANGUAGE_CODE])
  }

  val hasApiKey: Flow<Boolean> = context.zynexDataStore.data.map { prefs ->
    !prefs[Keys.ENCRYPTED_API_KEY].isNullOrBlank()
  }

  val maskedApiKey: Flow<String?> = context.zynexDataStore.data.map { prefs ->
    val encrypted = prefs[Keys.ENCRYPTED_API_KEY] ?: return@map null
    val plain = cryptoEngine.decrypt(encrypted) ?: return@map null
    AndroidKeystoreCryptoEngine.maskApiKey(plain)
  }

  val preferredChatModel: Flow<String> = context.zynexDataStore.data.map { prefs ->
    normalizeChatModel(prefs[Keys.PREFERRED_CHAT_MODEL])
  }

  val imageGenModel: Flow<String?> = context.zynexDataStore.data.map { prefs ->
    prefs[Keys.IMAGE_GEN_MODEL]?.takeIf { it.isNotBlank() }
  }

  suspend fun saveApiKey(rawKey: String) {
    val encrypted = cryptoEngine.encrypt(rawKey.trim())
    context.zynexDataStore.edit { prefs ->
      prefs[Keys.ENCRYPTED_API_KEY] = encrypted
    }
  }

  suspend fun getDecryptedApiKey(): String? {
    val encrypted = context.zynexDataStore.data.first()[Keys.ENCRYPTED_API_KEY] ?: return null
    return cryptoEngine.decrypt(encrypted)
  }

  suspend fun clearApiKey() {
    context.zynexDataStore.edit { prefs ->
      prefs.remove(Keys.ENCRYPTED_API_KEY)
      prefs.remove(Keys.IMAGE_GEN_MODEL)
      prefs.remove(Keys.PREFERRED_CHAT_MODEL)
    }
  }

  suspend fun setLanguage(language: AppLanguage) {
    context.zynexDataStore.edit { prefs ->
      prefs[Keys.LANGUAGE_CODE] = language.code
    }
  }

  suspend fun setDiscoveredModels(chatModel: String, imageGenModel: String?) {
    val safeModel = normalizeChatModel(chatModel)
    context.zynexDataStore.edit { prefs ->
      prefs[Keys.PREFERRED_CHAT_MODEL] = safeModel
      if (imageGenModel.isNullOrBlank()) {
        prefs.remove(Keys.IMAGE_GEN_MODEL)
      } else {
        prefs[Keys.IMAGE_GEN_MODEL] = imageGenModel
      }
    }
  }

  companion object {
    const val DEFAULT_CHAT_MODEL = "gemini-3.5-flash-lite"

    private val OBSOLETE_CHAT_MODELS = setOf(
      "gemini-2.5-flash",
      "gemini-2.5-flash-lite",
      "gemini-2.5-pro",
      "gemini-2.0-flash",
      "gemini-2.0-flash-lite",
      "gemini-1.5-flash",
      "gemini-1.5-pro",
      "gemini-pro",
    )

    fun normalizeChatModel(model: String?): String {
      val cleaned = model?.trim()?.removePrefix("models/")
      if (cleaned.isNullOrBlank() || cleaned in OBSOLETE_CHAT_MODELS) {
        return DEFAULT_CHAT_MODEL
      }
      return cleaned
    }
  }
}
