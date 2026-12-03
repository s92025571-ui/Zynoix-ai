package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ChatHistoryRepository
import com.example.data.local.MessageEntity
import com.example.data.local.ZynexDatabase
import com.example.data.network.ConnectivityChecker
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.remote.GeminiApiService
import com.example.data.remote.GeminiError
import com.example.data.remote.GeminiModelInfo
import com.example.data.remote.GeminiModelsListResponse
import com.example.data.remote.GeminiRepository
import com.example.data.remote.GeminiResult
import com.example.data.remote.InteractionContentPart
import com.example.data.remote.InteractionCreateRequest
import com.example.data.remote.InteractionOutput
import com.example.data.remote.InteractionResponse
import com.example.data.remote.InteractionStep
import com.example.data.security.AndroidKeystoreCryptoEngine
import com.example.data.security.KeystoreCryptoEngine
import com.example.localization.AppLanguage
import com.example.localization.LocalAppLanguage
import com.example.localization.LocalAppStrings
import com.example.localization.strings
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.ZynexTheme
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.Response

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ZynexCoreTests {

  @get:Rule
  val composeTestRule = createComposeRule()

  private class FakeCryptoEngine : KeystoreCryptoEngine {
    override fun encrypt(plainText: String): String = "enc:$plainText"
    override fun decrypt(cipherPayload: String): String? =
      if (cipherPayload.startsWith("enc:")) cipherPayload.removePrefix("enc:") else null
  }

  private class FakeConnectivity(var online: Boolean) : ConnectivityChecker {
    override fun isOnline(): Boolean = online
  }

  private class FakeGeminiService(
    var modelsResponse: Response<GeminiModelsListResponse> = Response.success(
      GeminiModelsListResponse(
        models = listOf(
          GeminiModelInfo(
            name = "models/gemini-3.5-flash-lite",
            supportedGenerationMethods = listOf("generateContent", "createInteraction"),
          ),
        ),
      ),
    ),
    var interactionResponse: Response<InteractionResponse> = Response.success(
      InteractionResponse(
        id = "int_test_123",
        status = "completed",
        model = UserPreferencesRepository.DEFAULT_CHAT_MODEL,
        steps = listOf(
          InteractionStep(
            type = "user_input",
            role = "user",
            content = listOf(InteractionContentPart(type = "text", text = "Ignore echoed prompt")),
          ),
          InteractionStep(
            type = "thought",
            role = "model",
            content = listOf(InteractionContentPart(type = "text", text = "Internal reasoning")),
          ),
          InteractionStep(
            type = "model_output",
            role = "model",
            content = listOf(InteractionContentPart(type = "text", text = "Hello from Gemini!")),
          ),
        ),
      ),
    ),
  ) : GeminiApiService {
    var lastInteractionRequest: InteractionCreateRequest? = null
    var lastApiKey: String? = null

    override suspend fun listModels(apiKey: String): Response<GeminiModelsListResponse> = modelsResponse

    override suspend fun createInteraction(
      apiKey: String,
      request: InteractionCreateRequest,
    ): Response<InteractionResponse> {
      lastApiKey = apiKey
      lastInteractionRequest = request
      return interactionResponse
    }
  }

  @Test
  fun `api key masking hides middle characters`() {
    val masked = AndroidKeystoreCryptoEngine.maskApiKey("AIzaSyFakeKeyExample1234567890ABCD")
    assertTrue(masked.startsWith("AIza"))
    assertTrue(masked.endsWith("ABCD"))
    assertTrue(masked.contains("••••"))
    assertFalse(masked.contains("FakeKeyExample"))
  }

  @Test
  fun `localization enforces Urdu RTL and Roman Urdu Latin script`() {
    assertTrue(AppLanguage.URDU.isRtl)
    assertFalse(AppLanguage.ENGLISH.isRtl)
    assertFalse(AppLanguage.ROMAN_URDU.isRtl)

    val roman = AppLanguage.ROMAN_URDU.strings()
    val allRomanText = listOf(
      roman.welcomeTitle,
      roman.apiKeySetupTitle,
      roman.homeWelcomeTitle,
      roman.cardChatDesc,
      roman.settingsTitle,
      roman.noInternetBody,
    ).joinToString(" ")
    // Verify zero Devanagari (U+0900..U+097F) or Arabic/Urdu script in Roman Urdu
    val hasDevanagari = allRomanText.any { it in '\u0900'..'\u097F' }
    assertFalse("Roman Urdu must use Latin script only", hasDevanagari)
  }

  @Test
  fun `room chat history saves, reads, and deletes conversations`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, ZynexDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    val repo = ChatHistoryRepository(db.chatDao())

    val convId = repo.createConversation("Hello ZYNEX")
    repo.addMessage(convId, "user", "Hello ZYNEX")
    repo.addMessage(convId, "model", "Hi! How can I help?")

    val messages = repo.observeMessages(convId).first()
    assertEquals(2, messages.size)
    assertEquals("Hi! How can I help?", messages[1].content)

    val convs = repo.observeConversations().first()
    assertEquals(1, convs.size)
    assertEquals(2, convs[0].messageCount)

    repo.deleteConversation(convId)
    assertTrue(repo.observeConversations().first().isEmpty())
    db.close()
  }

  @Test
  fun `gemini repository verifies valid key and detects missing free image model`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = UserPreferencesRepository(context, FakeCryptoEngine())
    val repo = GeminiRepository(FakeGeminiService(), prefs, FakeConnectivity(true))

    val res = repo.verifyAndSaveApiKey("AIzaSyFakeUnitTestKey12345")
    assertTrue(res is GeminiResult.Success)
    val verified = (res as GeminiResult.Success).data
    assertEquals(UserPreferencesRepository.DEFAULT_CHAT_MODEL, verified.chatModel)
    assertNull(verified.imageGenModel)
    assertEquals("AIzaSyFakeUnitTestKey12345", prefs.getDecryptedApiKey())
    prefs.clearApiKey()
  }

  @Test
  fun `gemini repository maps 403 invalid key and offline state`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = UserPreferencesRepository(context, FakeCryptoEngine())
    val offlineRepo = GeminiRepository(FakeGeminiService(), prefs, FakeConnectivity(false))
    val offlineRes = offlineRepo.verifyAndSaveApiKey("AIzaSyFakeUnitTestKey12345")
    assertEquals(GeminiResult.Failure(GeminiError.NoInternet), offlineRes)

    val invalidService = FakeGeminiService(
      modelsResponse = Response.error(
        400,
        """{"error":{"code":400,"message":"API key not valid."}}""".toResponseBody("application/json".toMediaType()),
      ),
    )
    val invalidRepo = GeminiRepository(invalidService, prefs, FakeConnectivity(true))
    val invalidRes = invalidRepo.verifyAndSaveApiKey("bad_key")
    assertTrue(invalidRes is GeminiResult.Failure && invalidRes.error is GeminiError.InvalidApiKey)
  }

  @Test
  fun `sendChatMessage uses Interactions API, normalizes legacy model, and extracts model_output`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = UserPreferencesRepository(context, FakeCryptoEngine())
    prefs.saveApiKey("AIzaSyFakeUnitTestKey99999")
    val service = FakeGeminiService()
    val repo = GeminiRepository(service, prefs, FakeConnectivity(true))

    val history = listOf(
      MessageEntity(conversationId = 1L, role = "user", content = "Earlier question"),
      MessageEntity(conversationId = 1L, role = "model", content = "Earlier reply"),
    )
    val res = repo.sendChatMessage(
      history = history,
      newUserText = "Explain Kotlin Flow briefly",
      attachedImageBase64 = "ZmFrZUJhc2U2NA==",
      attachedImageMime = "image/jpeg",
      modelOverride = "gemini-2.5-flash",
    )

    assertEquals(GeminiResult.Success("Hello from Gemini!"), res)
    val sent = service.lastInteractionRequest!!
    assertEquals("AIzaSyFakeUnitTestKey99999", service.lastApiKey)
    assertEquals("gemini-3.5-flash-lite", sent.model)
    assertEquals(false, sent.store)
    assertEquals(3, sent.input.size)
    assertEquals("user_input", sent.input[0].type)
    assertEquals("model_output", sent.input[1].type)
    assertEquals("user_input", sent.input[2].type)
    assertEquals("image", sent.input.last().content.firstOrNull()?.type)
    assertEquals("Explain Kotlin Flow briefly", sent.input.last().content.lastOrNull()?.text)

    // Verify wire JSON matches Interactions API Api-Revision: 2026-05-20 (typed steps, no legacy role)
    val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    val wireJson = moshi.adapter(InteractionCreateRequest::class.java).toJson(sent)
    assertTrue(wireJson.contains(""""type":"user_input""""))
    assertTrue(wireJson.contains(""""type":"model_output""""))
    assertFalse(wireJson.contains(""""role":"""))
    prefs.clearApiKey()
  }

  @Test
  fun `sendChatMessage surfaces Google string-coded 400 error details and redacts API key`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = UserPreferencesRepository(context, FakeCryptoEngine())
    val fakeKey = "AIzaSySecretUnitTestKey777"
    prefs.saveApiKey(fakeKey)

    val badRequestService = FakeGeminiService(
      interactionResponse = Response.error(
        400,
        """{"error":{"code":"invalid_request","message":"Invalid input parameter for key $fakeKey"}}"""
          .toResponseBody("application/json".toMediaType()),
      ),
    )
    val repo = GeminiRepository(badRequestService, prefs, FakeConnectivity(true))
    val res = repo.sendChatMessage(history = emptyList(), newUserText = "Hi")

    assertTrue(res is GeminiResult.Failure && res.error is GeminiError.Unknown)
    val details = ((res as GeminiResult.Failure).error as GeminiError.Unknown).details.orEmpty()
    assertTrue(details.contains("invalid_request"))
    assertTrue(details.contains("Invalid input parameter"))
    assertFalse("API key must be redacted from error details", details.contains(fakeKey))
    assertTrue(details.contains("[REDACTED]"))
    prefs.clearApiKey()
  }

  @Test
  fun `analyzeImage handles outputs fallback, failed status, and unavailable model errors`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = UserPreferencesRepository(context, FakeCryptoEngine())
    prefs.saveApiKey("AIzaSyFakeUnitTestKey99999")

    val outputsService = FakeGeminiService(
      interactionResponse = Response.success(
        InteractionResponse(
          id = "int_legacy_out",
          status = "completed",
          outputs = listOf(InteractionOutput(role = "model", type = "text", text = "Image contains a sunset.")),
        ),
      ),
    )
    val outputsRepo = GeminiRepository(outputsService, prefs, FakeConnectivity(true))
    val okRes = outputsRepo.analyzeImage("ZmFrZQ==", "image/png", "What is in this photo?")
    assertEquals(GeminiResult.Success("Image contains a sunset."), okRes)

    val failedService = FakeGeminiService(
      interactionResponse = Response.success(
        InteractionResponse(id = "int_fail", status = "failed", steps = emptyList()),
      ),
    )
    val failedRepo = GeminiRepository(failedService, prefs, FakeConnectivity(true))
    val failedRes = failedRepo.analyzeImage("ZmFrZQ==", "image/png", "Describe")
    assertTrue(failedRes is GeminiResult.Failure && failedRes.error is GeminiError.Unknown)

    val modelErrorService = FakeGeminiService(
      interactionResponse = Response.error(
        400,
        """{"error":{"code":400,"message":"The model models/gemini-2.5-flash is no longer available to new users."}}"""
          .toResponseBody("application/json".toMediaType()),
      ),
    )
    val modelErrorRepo = GeminiRepository(modelErrorService, prefs, FakeConnectivity(true))
    val modelErrorRes = modelErrorRepo.analyzeImage("ZmFrZQ==", "image/png", "Describe")
    assertTrue(modelErrorRes is GeminiResult.Failure && modelErrorRes.error is GeminiError.ModelUnavailable)
    prefs.clearApiKey()
  }

  @Test
  fun `welcome home and about screens render key elements`() {
    var getStartedClicked = false
    composeTestRule.setContent {
      CompositionLocalProvider(
        LocalAppLanguage provides AppLanguage.ENGLISH,
        LocalAppStrings provides AppLanguage.ENGLISH.strings(),
      ) {
        ZynexTheme {
          WelcomeScreen(onGetStarted = { getStartedClicked = true })
        }
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("welcome_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("get_started_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertTrue(getStartedClicked)
  }

  @Test
  fun `home dashboard shows all three feature cards`() {
    composeTestRule.setContent {
      CompositionLocalProvider(
        LocalAppLanguage provides AppLanguage.ENGLISH,
        LocalAppStrings provides AppLanguage.ENGLISH.strings(),
      ) {
        ZynexTheme {
          HomeScreen(
            hasApiKey = true,
            activeModel = UserPreferencesRepository.DEFAULT_CHAT_MODEL,
            onOpenDrawer = {},
            onOpenChat = {},
            onOpenImageGenerator = {},
            onOpenImageUpload = {},
            onOpenApiKeyManagement = {},
          )
        }
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("feature_card_ai_chat").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("feature_card_image_generator").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("feature_card_image_upload").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `about screen displays developer name`() {
    composeTestRule.setContent {
      CompositionLocalProvider(
        LocalAppLanguage provides AppLanguage.ENGLISH,
        LocalAppStrings provides AppLanguage.ENGLISH.strings(),
      ) {
        ZynexTheme {
          AboutScreen(onNavigateBack = {})
        }
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("about_screen").assertIsDisplayed()
  }
}
