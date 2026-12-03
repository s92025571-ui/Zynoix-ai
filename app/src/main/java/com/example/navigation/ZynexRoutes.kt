package com.example.navigation

object ZynexRoutes {
  const val SPLASH = "splash"
  const val WELCOME = "welcome"
  const val API_KEY_SETUP = "api_key_setup"
  const val HOME = "home"
  const val AI_CHAT_PATTERN = "ai_chat?conversationId={conversationId}"
  const val IMAGE_GENERATOR = "image_generator"
  const val IMAGE_UPLOAD = "image_upload"
  const val CHAT_HISTORY = "chat_history"
  const val GENERATED_IMAGES = "generated_images"
  const val API_KEY_MANAGEMENT = "api_key_management"
  const val SETTINGS = "settings"
  const val ABOUT = "about"

  fun aiChat(conversationId: Long = -1L): String = "ai_chat?conversationId=$conversationId"
}
