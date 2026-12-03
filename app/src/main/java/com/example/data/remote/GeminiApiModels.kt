package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GeminiModelsListResponse(
  @Json(name = "models") val models: List<GeminiModelInfo> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class GeminiModelInfo(
  @Json(name = "name") val name: String = "",
  @Json(name = "displayName") val displayName: String? = null,
  @Json(name = "description") val description: String? = null,
  @Json(name = "supportedGenerationMethods") val supportedGenerationMethods: List<String> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class GeminiGenerateRequest(
  @Json(name = "contents") val contents: List<GeminiContent>,
  @Json(name = "systemInstruction") val systemInstruction: GeminiContent? = null,
  @Json(name = "generationConfig") val generationConfig: GeminiGenerationConfig? = null,
)

@JsonClass(generateAdapter = true)
data class GeminiContent(
  @Json(name = "role") val role: String? = null,
  @Json(name = "parts") val parts: List<GeminiPart>,
)

@JsonClass(generateAdapter = true)
data class GeminiPart(
  @Json(name = "text") val text: String? = null,
  @Json(name = "inlineData") val inlineData: GeminiInlineData? = null,
)

@JsonClass(generateAdapter = true)
data class GeminiInlineData(
  @Json(name = "mimeType") val mimeType: String,
  @Json(name = "data") val data: String,
)

@JsonClass(generateAdapter = true)
data class GeminiGenerationConfig(
  @Json(name = "temperature") val temperature: Float? = null,
  @Json(name = "maxOutputTokens") val maxOutputTokens: Int? = null,
  @Json(name = "responseModalities") val responseModalities: List<String>? = null,
  @Json(name = "imageConfig") val imageConfig: GeminiImageConfig? = null,
)

@JsonClass(generateAdapter = true)
data class GeminiImageConfig(
  @Json(name = "aspectRatio") val aspectRatio: String,
)

@JsonClass(generateAdapter = true)
data class GeminiGenerateResponse(
  @Json(name = "candidates") val candidates: List<GeminiCandidate>? = null,
  @Json(name = "promptFeedback") val promptFeedback: GeminiPromptFeedback? = null,
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(
  @Json(name = "content") val content: GeminiContent? = null,
  @Json(name = "finishReason") val finishReason: String? = null,
)

@JsonClass(generateAdapter = true)
data class GeminiPromptFeedback(
  @Json(name = "blockReason") val blockReason: String? = null,
)

@JsonClass(generateAdapter = true)
data class GeminiErrorEnvelope(
  @Json(name = "error") val error: GeminiApiErrorBody? = null,
)

@JsonClass(generateAdapter = true)
data class GeminiApiErrorBody(
  @Json(name = "code") val code: Int? = null,
  @Json(name = "message") val message: String? = null,
  @Json(name = "status") val status: String? = null,
)
