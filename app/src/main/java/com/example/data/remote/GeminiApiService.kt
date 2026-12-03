package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST

interface GeminiApiService {
  @GET("v1beta/models")
  suspend fun listModels(
    @Header("x-goog-api-key") apiKey: String,
  ): Response<GeminiModelsListResponse>

  @Headers(
    "Content-Type: application/json",
    "Api-Revision: 2026-05-20",
  )
  @POST("v1beta/interactions")
  suspend fun createInteraction(
    @Header("x-goog-api-key") apiKey: String,
    @Body request: InteractionCreateRequest,
  ): Response<InteractionResponse>

  companion object {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    fun create(): GeminiApiService {
      val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

      // No body/header logging interceptors to prevent API key leakage in logs.
      val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

      return Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(GeminiApiService::class.java)
    }
  }
}
