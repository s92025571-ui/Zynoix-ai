package com.example.data.remote

import com.example.data.local.MessageEntity
import com.example.data.network.ConnectivityChecker
import com.example.data.preferences.UserPreferencesRepository
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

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
          return@withContext GeminiResult.Failure(mapHttpError(response.code(), response.errorBody()?.string(), trimmed))
        }
        val models = response.body()?.models.orEmpty()
        val chatModel = selectBestFreeChatModel(models)
        val imageModel = selectFreeImageGenModel(models)
        val supportsAspect = imageModel != null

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
          return@withContext GeminiResult.Failure(mapHttpError(response.code(), response.errorBody()?.string(), key))
        }
        val models = response.body()?.models.orEmpty()
        val chatModel = selectBestFreeChatModel(models)
        val imageModel = selectFreeImageGenModel(models)
        val supportsAspect = imageModel != null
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

    val model = UserPreferencesRepository.normalizeChatModel(modelOverride)
    val turns = mutableListOf<InteractionTurn>()

    // Build prior typed steps cleanly (user_input / model_output), merging consecutive same-type steps.
    history.takeLast(16).forEach { msg ->
      if (msg.content.isNotBlank()) {
        val stepType = if (msg.role == "model") "model_output" else "user_input"
        val part = InteractionContentPart(type = "text", text = msg.content)
        val last = turns.lastOrNull()
        if (last != null && last.type == stepType) {
          turns[turns.lastIndex] = last.copy(content = last.content + part)
        } else {
          turns.add(InteractionTurn(type = stepType, content = listOf(part)))
        }
      }
    }

    // Current turn (always user_input with optional inline image)
    val currentParts = mutableListOf<InteractionContentPart>()
    if (!attachedImageBase64.isNullOrBlank() && !attachedImageMime.isNullOrBlank()) {
      currentParts.add(
        InteractionContentPart(
          type = "image",
          mimeType = attachedImageMime,
          data = attachedImageBase64,
        ),
      )
    }
    currentParts.add(
      InteractionContentPart(
        type = "text",
        text = newUserText.ifBlank { "Please analyze the attached image in detail." },
      ),
    )

    val lastTurn = turns.lastOrNull()
    if (lastTurn != null && lastTurn.type == "user_input") {
      turns[turns.lastIndex] = lastTurn.copy(content = lastTurn.content + currentParts)
    } else {
      turns.add(InteractionTurn(type = "user_input", content = currentParts))
    }

    val request = InteractionCreateRequest(
      model = model,
      input = turns,
      systemInstruction = "You are ZYNEX AI, a helpful, concise, accurate AI assistant running directly on the user's Google Gemini API key.",
      store = false,
    )

    try {
      val response = apiService.createInteraction(apiKey = key, request = request)
      if (!response.isSuccessful) {
        return@withContext GeminiResult.Failure(mapHttpError(response.code(), response.errorBody()?.string(), key))
      }
      val body = response.body()
      if (body?.status.equals("failed", ignoreCase = true)) {
        return@withContext GeminiResult.Failure(GeminiError.Unknown("Gemini interaction failed."))
      }
      val text = extractOutputText(body)
      if (text.isNullOrBlank()) {
        GeminiResult.Failure(
          GeminiError.Unknown(body?.status?.let { "Empty response ($it)" } ?: "Empty response returned by Gemini."),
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
    val model = UserPreferencesRepository.normalizeChatModel(modelOverride)
    val request = InteractionCreateRequest(
      model = model,
      input = listOf(
        InteractionTurn(
          type = "user_input",
          content = listOf(
            InteractionContentPart(type = "image", mimeType = mimeType, data = imageBase64),
            InteractionContentPart(type = "text", text = question),
          ),
        ),
      ),
      store = false,
    )
    try {
      val response = apiService.createInteraction(apiKey = key, request = request)
      if (!response.isSuccessful) {
        return@withContext GeminiResult.Failure(mapHttpError(response.code(), response.errorBody()?.string(), key))
      }
      val body = response.body()
      if (body?.status.equals("failed", ignoreCase = true)) {
        return@withContext GeminiResult.Failure(GeminiError.Unknown("Gemini interaction failed."))
      }
      val text = extractOutputText(body)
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

    val request = InteractionCreateRequest(
      model = model,
      input = listOf(
        InteractionTurn(
          type = "user_input",
          content = listOf(InteractionContentPart(type = "text", text = prompt)),
        ),
      ),
      store = false,
      responseFormat = InteractionResponseFormat(
        type = "image",
        mimeType = "image/jpeg",
        aspectRatio = aspectRatio?.takeIf { it.isNotBlank() },
      ),
    )

    try {
      val response = apiService.createInteraction(apiKey = key, request = request)
      if (!response.isSuccessful) {
        val rawBody = response.errorBody()?.string()
        val mapped = mapHttpError(response.code(), rawBody, key)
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
            GeminiError.ImageGenUnavailable(parseApiMessage(rawBody, key) ?: "Free image generation unavailable on this key."),
          )
        }
        return@withContext GeminiResult.Failure(mapped)
      }

      val imagePayload = extractOutputImage(response.body())
      if (imagePayload == null) {
        return@withContext GeminiResult.Failure(
          GeminiError.ImageGenUnavailable("Model did not return image bytes on this free-tier request."),
        )
      }
      GeminiResult.Success(imagePayload)
    } catch (e: SocketTimeoutException) {
      GeminiResult.Failure(GeminiError.NetworkTimeout)
    } catch (e: UnknownHostException) {
      GeminiResult.Failure(GeminiError.NoInternet)
    } catch (e: IOException) {
      GeminiResult.Failure(GeminiError.Unknown(sanitizeErrorMessage(e.message, key)))
    }
  }

  private fun extractOutputText(response: InteractionResponse?): String? {
    if (response == null) return null

    // Api-Revision: 2026-05-20 observable steps timeline
    val stepTexts = response.steps.orEmpty()
      .filter { step ->
        val type = step.type?.lowercase()
        val role = step.role?.lowercase()
        type == "model_output" || (type == null && role == "model")
      }
      .flatMap { step ->
        val contentTexts = step.content.orEmpty()
          .filter { it.type == "text" }
          .mapNotNull { it.text?.takeIf(String::isNotBlank) }
        if (contentTexts.isNotEmpty()) {
          contentTexts
        } else {
          listOfNotNull(step.text?.takeIf(String::isNotBlank))
        }
      }
    if (stepTexts.isNotEmpty()) {
      return stepTexts.joinToString("\n").trim()
    }

    // Fallback for legacy outputs array
    val outputs = response.outputs ?: return null
    val textParts = outputs
      .filter { it.type == "text" || (it.type == null && !it.text.isNullOrBlank()) }
      .mapNotNull { it.text?.takeIf(String::isNotBlank) }
    if (textParts.isNotEmpty()) {
      return textParts.joinToString("\n").trim()
    }
    return outputs.mapNotNull { it.text?.takeIf(String::isNotBlank) }.joinToString("\n").trim().ifBlank { null }
  }

  private fun extractOutputImage(response: InteractionResponse?): GeneratedImagePayload? {
    if (response == null) return null

    // Check Api-Revision: 2026-05-20 steps timeline first
    for (step in response.steps.orEmpty()) {
      val type = step.type?.lowercase()
      if (type == "user_input" || type == "thought") continue
      val contentImage = step.content.orEmpty().firstOrNull { !it.data.isNullOrBlank() }
      if (contentImage?.data != null) {
        return GeneratedImagePayload(
          mimeType = contentImage.mimeType ?: "image/png",
          base64Data = contentImage.data,
        )
      }
      if (!step.data.isNullOrBlank()) {
        return GeneratedImagePayload(
          mimeType = step.mimeType ?: "image/png",
          base64Data = step.data,
        )
      }
    }

    // Fallback to outputs array
    val imageOutput = response.outputs.orEmpty().firstOrNull { !it.data.isNullOrBlank() }
    if (imageOutput?.data != null) {
      return GeneratedImagePayload(
        mimeType = imageOutput.mimeType ?: "image/png",
        base64Data = imageOutput.data,
      )
    }
    return null
  }

  private fun selectBestFreeChatModel(models: List<GeminiModelInfo>): String {
    val availableNames = models
      .filter {
        it.supportedGenerationMethods.isEmpty() ||
          it.supportedGenerationMethods.contains("generateContent") ||
          it.supportedGenerationMethods.contains("createInteraction")
      }
      .map { it.name.removePrefix("models/") }

    val preferredOrder = listOf(
      UserPreferencesRepository.DEFAULT_CHAT_MODEL,
      "gemini-3.5-flash",
      "gemini-3-flash-preview",
      "gemini-3.0-flash",
    )
    for (candidate in preferredOrder) {
      if (availableNames.contains(candidate)) return candidate
    }
    return availableNames.firstOrNull {
      it.startsWith("gemini-3") && it.contains("flash") && !it.contains("image") && !it.contains("tts")
    } ?: UserPreferencesRepository.DEFAULT_CHAT_MODEL
  }

  private fun selectFreeImageGenModel(models: List<GeminiModelInfo>): String? {
    val availableNames = models
      .filter {
        it.supportedGenerationMethods.isEmpty() ||
          it.supportedGenerationMethods.contains("generateContent") ||
          it.supportedGenerationMethods.contains("createInteraction")
      }
      .map { it.name.removePrefix("models/") }

    val freeImageCandidates = listOf(
      "gemini-3.1-flash-image",
      "gemini-nano-banana-2.1",
      "gemini-3-pro-image",
    )
    return freeImageCandidates.firstOrNull { availableNames.contains(it) }
  }

  private fun parseApiMessage(errorBody: String?, apiKey: String = ""): String? {
    if (errorBody.isNullOrBlank()) return null
    val trimmed = errorBody.trim()
    val extracted = try {
      when {
        trimmed.startsWith("{") -> extractMessageFromJsonObject(JSONObject(trimmed))
        trimmed.startsWith("[") -> {
          val arr = JSONArray(trimmed)
          if (arr.length() > 0) extractMessageFromJsonObject(arr.optJSONObject(0)) else null
        }
        else -> null
      }
    } catch (_: Exception) {
      null
    }
    val raw = extracted?.takeIf { it.isNotBlank() } ?: trimmed.take(300)
    return sanitizeErrorMessage(raw, apiKey)?.takeIf { it.isNotBlank() }
  }

  private fun extractMessageFromJsonObject(obj: JSONObject?): String? {
    if (obj == null) return null
    val errObj = obj.optJSONObject("error")
    if (errObj != null) {
      val msg = errObj.optString("message").trim()
      val codeStr = errObj.optString("code").trim().takeIf { it.isNotEmpty() && it != "null" }
      val statusStr = errObj.optString("status").trim().takeIf { it.isNotEmpty() && it != "null" }
      val tag = codeStr ?: statusStr
      if (msg.isNotEmpty()) {
        return if (tag != null && !msg.contains(tag, ignoreCase = true)) "$tag: $msg" else msg
      }
      if (tag != null) return tag
    }
    return obj.optString("message").trim().takeIf { it.isNotEmpty() }
      ?: obj.optString("detail").trim().takeIf { it.isNotEmpty() }
  }

  private fun mapHttpError(code: Int, errorBody: String?, apiKey: String = ""): GeminiError {
    val message = parseApiMessage(errorBody, apiKey)
    val lower = message.orEmpty().lowercase()
    return when (code) {
      400 -> {
        when {
          lower.contains("api key") || lower.contains("api_key_invalid") -> GeminiError.InvalidApiKey(message)
          lower.contains("no longer available") || lower.contains("not found") || lower.contains("unsupported model") ->
            GeminiError.ModelUnavailable(message)
          else -> GeminiError.Unknown(message ?: "Bad request (HTTP 400)")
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
    if (key.isBlank()) return msg
    return msg.replace(key, "[REDACTED]")
  }
}
