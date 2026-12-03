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

// Google Gemini Interactions API (/v1beta/interactions) DTOs

@JsonClass(generateAdapter = true)
data class InteractionCreateRequest(
  @Json(name = "model") val model: String,
  @Json(name = "input") val input: List<InteractionTurn>,
  @Json(name = "system_instruction") val systemInstruction: String? = null,
  @Json(name = "store") val store: Boolean = false,
  @Json(name = "generation_config") val generationConfig: InteractionGenerationConfig? = null,
  @Json(name = "response_format") val responseFormat: InteractionResponseFormat? = null,
)

@JsonClass(generateAdapter = true)
data class InteractionTurn(
  @Json(name = "role") val role: String,
  @Json(name = "content") val content: List<InteractionContentPart>,
)

@JsonClass(generateAdapter = true)
data class InteractionContentPart(
  @Json(name = "type") val type: String,
  @Json(name = "text") val text: String? = null,
  @Json(name = "mime_type") val mimeType: String? = null,
  @Json(name = "data") val data: String? = null,
)

@JsonClass(generateAdapter = true)
data class InteractionGenerationConfig(
  @Json(name = "temperature") val temperature: Float? = null,
  @Json(name = "max_output_tokens") val maxOutputTokens: Int? = null,
  @Json(name = "thinking_level") val thinkingLevel: String? = null,
)

@JsonClass(generateAdapter = true)
data class InteractionResponseFormat(
  @Json(name = "type") val type: String,
  @Json(name = "mime_type") val mimeType: String? = null,
  @Json(name = "aspect_ratio") val aspectRatio: String? = null,
)

@JsonClass(generateAdapter = true)
data class InteractionResponse(
  @Json(name = "id") val id: String? = null,
  @Json(name = "status") val status: String? = null,
  @Json(name = "model") val model: String? = null,
  @Json(name = "steps") val steps: List<InteractionStep>? = null,
  @Json(name = "outputs") val outputs: List<InteractionOutput>? = null,
)

@JsonClass(generateAdapter = true)
data class InteractionStep(
  @Json(name = "type") val type: String? = null,
  @Json(name = "role") val role: String? = null,
  @Json(name = "status") val status: String? = null,
  @Json(name = "content") val content: List<InteractionContentPart>? = null,
  @Json(name = "text") val text: String? = null,
  @Json(name = "mime_type") val mimeType: String? = null,
  @Json(name = "data") val data: String? = null,
)

@JsonClass(generateAdapter = true)
data class InteractionOutput(
  @Json(name = "index") val index: Int? = null,
  @Json(name = "role") val role: String? = null,
  @Json(name = "type") val type: String? = null,
  @Json(name = "text") val text: String? = null,
  @Json(name = "mime_type") val mimeType: String? = null,
  @Json(name = "data") val data: String? = null,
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
