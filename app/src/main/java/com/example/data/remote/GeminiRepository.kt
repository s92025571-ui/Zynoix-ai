package com.example.data.remote

import com.example.data.local.MessageEntity
import com.example.data.network.ConnectivityChecker
import com.example.data.preferences.UserPreferencesRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed class GeminiError {
  data object NoInternet : GeminiError()
  data object MissingApiKey : GeminiError()
  data class InvalidApiKey(val details: String? = null) : GeminiError()
  data class QuotaExceeded(val details: String? = null) : GeminiError()
  data class ModelUnavailable(val details: String? = null) : GeminiError()
  data object NetworkTimeout : GeminiError()
  data class ServerError(val code: Int, val details: String? = null) : GeminiError()
  data class ImageGenUnavailable(val reason: String) : GeminiError()
  data class Unknown(val details: String? = null) : GeminiError()
}

sealed class GeminiResult<out T> {
  data class Success<T>(val data: T) : GeminiResult<T>()
  data class Failure(val error: GeminiError) : GeminiResult<Nothing>()
}

data class VerifiedKeyModels(
  val chatModel: String,
  val imageGenModel: String?,
  val supportsAspectRatioConfig: Boolean,
)

data class GeneratedImagePayload(
  val mimeType: String,
  val base64Data: String,
)

class GeminiRepository(
  private val apiService: GeminiApiService,
  private val preferencesRepository: UserPreferencesRepository,
  private val connectivityChecker: ConnectivityChecker,
) {
  private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
  private val errorAdapter = moshi.adapter(GeminiErrorEnvelope::class.java)

  suspend fun verifyAndSaveApiKey(rawKey: String): GeminiResult<VerifiedKeyModels> =
    withContext(Dispatchers.IO) {
      val trimmed = rawKey.trim()
      if (trimmed.isEmpty()) {
        return@withContext GeminiResult.Failure(GeminiError.InvalidApiKey("Empty key"))
      }
      if (!connectivityChecker.isOnline()) {
        return@withContext GeminiResult.Failure(GeminiError.NoInternet)
      }
      try {
        val response = apiService.listModels(trimmed)
        if (!response.isSuccessful) {
          return@withContext GeminiResult.Failure(mapHttpError(response.code(), response.errorBody()?.string()))
        }
        val models = response.body()?.models.orEmpty()
        val chatModel = selectBestFreeChatModel(models)
        val imageModel = selectFreeImageGenModel(models)
        val supportsAspect = imageModel?.contains("2.5") == true

        preferencesRepository.saveApiKey(trimmed)
        preferencesRepository.setDiscoveredModels(chatModel, imageModel)
        GeminiResult.Success(
          VerifiedKeyModels(
            chatModel = chatModel,
            imageGenModel = imageModel,
            supportsAspectRatioConfig = supportsAspect,
          ),
        )
      } catch (e: SocketTimeoutException) {
        GeminiResult.Failure(GeminiError.NetworkTimeout)
      } catch (e: UnknownHostException) {
        GeminiResult.Failure(GeminiError.NoInternet)
      } catch (e: IOException) {
        GeminiResult.Failure(GeminiError.Unknown(sanitizeErrorMessage(e.message, trimmed)))
      }
    }

  suspend fun refreshAvailableModels(): GeminiResult<VerifiedKeyModels> =
    withContext(Dispatchers.IO) {
      val key = preferencesRepository.getDecryptedApiKey()
        ?: return@withContext GeminiResult.Failure(GeminiError.MissingApiKey)
      if (!connectivityChecker.isOnline()) {
        return@withContext GeminiResult.Failure(GeminiError.NoInternet)
      }
      try {
        val response = apiService.listModels(key)
        if (!response.isSuccessful) {
          return@withContext GeminiResult.Failure(mapHttpError(response.code(), response.errorBody()?.string()))
        }
        val models = response.body()?.models.orEmpty()
        val chatModel = selectBestFreeChatModel(models)
        val imageModel = selectFreeImageGenModel(models)
        val supportsAspect = imageModel?.contains("2.5") == true
        preferencesRepository.setDiscoveredModels(chatModel, imageModel)
        GeminiResult.Success(
          VerifiedKeyModels(
            chatModel = chatModel,
            imageGenModel = imageModel,
            supportsAspectRatioConfig = supportsAspect,
          ),
        )
      } catch (e: SocketTimeoutException) {
        GeminiResult.Failure(GeminiError.NetworkTimeout)
      } catch (e: UnknownHostException) {
        GeminiResult.Failure(GeminiError.NoInternet)
      } catch (e: IOException) {
        GeminiResult.Failure(GeminiError.Unknown(sanitizeErrorMessage(e.message, key)))
      }
    }

  suspend fun sendChatMessage(
    history: List<MessageEntity>,
    newUserText: String,
    attachedImageBase64: String? = null,
    attachedImageMime: String? = null,
    modelOverride: String? = null,
  ): GeminiResult<String> = withContext(Dispatchers.IO) {
    val key = preferencesRepository.getDecryptedApiKey()
      ?: return@withContext GeminiResult.Failure(GeminiError.MissingApiKey)
    if (!connectivityChecker.isOnline()) {
      return@withContext GeminiResult.Failure(GeminiError.NoInternet)
    }

    val model = modelOverride ?: UserPreferencesRepository.DEFAULT_CHAT_MODEL
    val contents = mutableListOf<GeminiContent>()

    // Include prior turns (text context)
    history.takeLast(16).forEach { msg ->
      if (msg.content.isNotBlank()) {
        contents.add(
          GeminiContent(
            role = if (msg.role == "model") "model" else "user",
            parts = listOf(GeminiPart(text = msg.content)),
          ),
        )
      }
    }

    // Current turn (text + optional image)
    val currentParts = mutableListOf<GeminiPart>()
    if (!attachedImageBase64.isNullOrBlank() && !attachedImageMime.isNullOrBlank()) {
      currentParts.add(
        GeminiPart(
          inlineData = GeminiInlineData(
            mimeType = attachedImageMime,
            data = attachedImageBase64,
          ),
        ),
      )
    }
    currentParts.add(
      GeminiPart(
        text = newUserText.ifBlank { "Please analyze the attached image in detail." },
      ),
    )
    contents.add(GeminiContent(role = "user", parts = currentParts))

    val request = GeminiGenerateRequest(
      contents = contents,
      systemInstruction = GeminiContent(
        parts = listOf(
          GeminiPart(
            text = "You are ZYNEX AI, a helpful, concise, accurate AI assistant running directly on the user's Google Gemini API key.",
          ),
        ),
      ),
      generationConfig = GeminiGenerationConfig(temperature = 0.7f),
    )

    try {
      val response = apiService.generateContent(model = model, apiKey = key, request = request)
      if (!response.isSuccessful) {
        return@withContext GeminiResult.Failure(mapHttpError(response.code(), response.errorBody()?.string()))
      }
      val body = response.body()
      val text = body?.candidates
        ?.firstOrNull()
        ?.content
        ?.parts
        ?.mapNotNull { it.text }
        ?.joinToString("\n")
        ?.trim()
      if (text.isNullOrBlank()) {
        val reason = body?.promptFeedback?.blockReason ?: body?.candidates?.firstOrNull()?.finishReason
        GeminiResult.Failure(
          GeminiError.Unknown(reason ?: "Empty response returned by Gemini."),
        )
      } else {
        GeminiResult.Success(text)
      }
    } catch (e: SocketTimeoutException) {
      GeminiResult.Failure(GeminiError.NetworkTimeout)
    } catch (e: UnknownHostException) {
      GeminiResult.Failure(GeminiError.NoInternet)
    } catch (e: IOException) {
      GeminiResult.Failure(GeminiError.Unknown(sanitizeErrorMessage(e.message, key)))
    }
  }

  suspend fun analyzeImage(
    imageBase64: String,
    mimeType: String,
    question: String,
    modelOverride: String? = null,
  ): GeminiResult<String> = withContext(Dispatchers.IO) {
    val key = preferencesRepository.getDecryptedApiKey()
      ?: return@withContext GeminiResult.Failure(GeminiError.MissingApiKey)
    if (!connectivityChecker.isOnline()) {
      return@withContext GeminiResult.Failure(GeminiError.NoInternet)
    }
    val model = modelOverride ?: UserPreferencesRepository.DEFAULT_CHAT_MODEL
    val request = GeminiGenerateRequest(
      contents = listOf(
        GeminiContent(
          role = "user",
          parts = listOf(
            GeminiPart(inlineData = GeminiInlineData(mimeType = mimeType, data = imageBase64)),
            GeminiPart(text = question),
          ),
        ),
      ),
    )
    try {
      val response = apiService.generateContent(model = model, apiKey = key, request = request)
      if (!response.isSuccessful) {
        return@withContext GeminiResult.Failure(mapHttpError(response.code(), response.errorBody()?.string()))
      }
      val text = response.body()?.candidates
        ?.firstOrNull()
        ?.content
        ?.parts
        ?.mapNotNull { it.text }
        ?.joinToString("\n")
        ?.trim()
      if (text.isNullOrBlank()) {
        GeminiResult.Failure(GeminiError.Unknown("No analysis text returned by Gemini."))
      } else {
        GeminiResult.Success(text)
      }
    } catch (e: SocketTimeoutException) {
      GeminiResult.Failure(GeminiError.NetworkTimeout)
    } catch (e: UnknownHostException) {
      GeminiResult.Failure(GeminiError.NoInternet)
    } catch (e: IOException) {
      GeminiResult.Failure(GeminiError.Unknown(sanitizeErrorMessage(e.message, key)))
    }
  }

  suspend fun generateImageWithFreeModel(
    model: String,
    prompt: String,
    aspectRatio: String?,
  ): GeminiResult<GeneratedImagePayload> = withContext(Dispatchers.IO) {
    val key = preferencesRepository.getDecryptedApiKey()
      ?: return@withContext GeminiResult.Failure(GeminiError.MissingApiKey)
    if (!connectivityChecker.isOnline()) {
      return@withContext GeminiResult.Failure(GeminiError.NoInternet)
    }

    // Only include imageConfig when the discovered free model supports it
    val supportsAspect = model.contains("2.5") && !aspectRatio.isNullOrBlank()
    val request = GeminiGenerateRequest(
      contents = listOf(
        GeminiContent(
          role = "user",
          parts = listOf(GeminiPart(text = prompt)),
        ),
      ),
      generationConfig = GeminiGenerationConfig(
        responseModalities = listOf("TEXT", "IMAGE"),
        imageConfig = if (supportsAspect) GeminiImageConfig(aspectRatio = aspectRatio!!) else null,
      ),
    )

    try {
      val response = apiService.generateContent(model = model, apiKey = key, request = request)
      if (!response.isSuccessful) {
        val rawBody = response.errorBody()?.string()
        val mapped = mapHttpError(response.code(), rawBody)
        // If Gemini rejects image generation due to free-tier limit: 0, billing, or modality unsupported
        val lower = rawBody.orEmpty().lowercase()
        if (response.code() in listOf(400, 403, 404, 429) &&
          (lower.contains("limit: 0") ||
            lower.contains("billing") ||
            lower.contains("not supported") ||
            lower.contains("not found") ||
            lower.contains("modality") ||
            lower.contains("image generation"))
        ) {
          return@withContext GeminiResult.Failure(
            GeminiError.ImageGenUnavailable(parseApiMessage(rawBody) ?: "Free image generation unavailable on this key."),
          )
        }
        return@withContext GeminiResult.Failure(mapped)
      }

      val inlineData = response.body()?.candidates
        ?.firstOrNull()
        ?.content
        ?.parts
        ?.firstOrNull { it.inlineData != null }
        ?.inlineData

      if (inlineData == null || inlineData.data.isBlank()) {
        return@withContext GeminiResult.Failure(
          GeminiError.ImageGenUnavailable("Model did not return image bytes on this free-tier request."),
        )
      }
      GeminiResult.Success(
        GeneratedImagePayload(
          mimeType = inlineData.mimeType,
          base64Data = inlineData.data,
        ),
      )
    } catch (e: SocketTimeoutException) {
      GeminiResult.Failure(GeminiError.NetworkTimeout)
    } catch (e: UnknownHostException) {
      GeminiResult.Failure(GeminiError.NoInternet)
    } catch (e: IOException) {
      GeminiResult.Failure(GeminiError.Unknown(sanitizeErrorMessage(e.message, key)))
    }
  }

  private fun selectBestFreeChatModel(models: List<GeminiModelInfo>): String {
    val chatCapable = models
      .filter { it.supportedGenerationMethods.contains("generateContent") }
      .map { it.name.removePrefix("models/") }

    val preferredOrder = listOf(
      "gemini-2.5-flash",
      "gemini-2.5-flash-lite",
      "gemini-2.0-flash",
      "gemini-2.0-flash-lite",
      "gemini-1.5-flash",
    )
    for (candidate in preferredOrder) {
      if (chatCapable.contains(candidate)) return candidate
    }
    return chatCapable.firstOrNull {
      it.startsWith("gemini-") && it.contains("flash") && !it.contains("image") && !it.contains("tts")
    } ?: UserPreferencesRepository.DEFAULT_CHAT_MODEL
  }

  private fun selectFreeImageGenModel(models: List<GeminiModelInfo>): String? {
    val generateCapable = models
      .filter { it.supportedGenerationMethods.contains("generateContent") }
      .map { it.name.removePrefix("models/") }

    // Only match genuine Gemini generateContent image-output models (never paid Imagen models)
    val freeImageCandidates = listOf(
      "gemini-2.5-flash-image",
      "gemini-2.0-flash-preview-image-generation",
      "gemini-2.0-flash-exp-image-generation",
    )
    return freeImageCandidates.firstOrNull { generateCapable.contains(it) }
  }

  private fun parseApiMessage(errorBody: String?): String? {
    if (errorBody.isNullOrBlank()) return null
    return try {
      errorAdapter.fromJson(errorBody)?.error?.message
    } catch (_: Exception) {
      null
    }
  }

  private fun mapHttpError(code: Int, errorBody: String?): GeminiError {
    val message = parseApiMessage(errorBody)
    val lower = message.orEmpty().lowercase()
    return when (code) {
      400 -> {
        if (lower.contains("api key") || lower.contains("api_key_invalid")) {
          GeminiError.InvalidApiKey(message)
        } else {
          GeminiError.Unknown(message ?: "Bad request (400)")
        }
      }
      401, 403 -> {
        if (lower.contains("key") || lower.contains("permission") || lower.contains("unregistered")) {
          GeminiError.InvalidApiKey(message)
        } else {
          GeminiError.ModelUnavailable(message)
        }
      }
      404 -> GeminiError.ModelUnavailable(message)
      429 -> GeminiError.QuotaExceeded(message)
      in 500..599 -> GeminiError.ServerError(code, message)
      else -> GeminiError.Unknown(message ?: "HTTP $code")
    }
  }

  private fun sanitizeErrorMessage(msg: String?, key: String): String? {
    if (msg == null) return null
    return msg.replace(key, "[REDACTED]")
  }
}
