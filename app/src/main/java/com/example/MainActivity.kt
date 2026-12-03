package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.preferences.UserPreferencesRepository
import com.example.localization.AppLanguage
import com.example.localization.LocalAppLanguage
import com.example.localization.LocalAppStrings
import com.example.localization.strings
import com.example.navigation.ZynexRoutes
import com.example.ui.components.ZynexDrawerContent
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AiChatScreen
import com.example.ui.screens.ApiKeyManagementScreen
import com.example.ui.screens.ApiKeySetupScreen
import com.example.ui.screens.ChatHistoryScreen
import com.example.ui.screens.GeneratedImagesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ImageStudioScreen
import com.example.ui.screens.ImageUploadScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.ZynexTheme
import com.example.ui.viewmodel.ApiKeyViewModel
import com.example.ui.viewmodel.ChatViewModel
import com.example.ui.viewmodel.ImageStudioViewModel
import com.example.ui.viewmodel.ImageUploadViewModel
import com.example.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
    )

    val container = application as AppContainer
    setContent {
      ZynexAppRoot(container = container)
    }
  }
}

@Composable
fun ZynexAppRoot(container: AppContainer) {
  val selectedLanguage by container.preferencesRepository.selectedLanguage
    .collectAsStateWithLifecycle(initialValue = AppLanguage.ENGLISH)
  val hasSavedKey by container.preferencesRepository.hasApiKey
    .map<Boolean, Boolean?> { it }
    .collectAsStateWithLifecycle(initialValue = null)
  val activeModel by container.preferencesRepository.preferredChatModel
    .collectAsStateWithLifecycle(initialValue = UserPreferencesRepository.DEFAULT_CHAT_MODEL)

  val strings = selectedLanguage.strings()
  val layoutDirection = if (selectedLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

  CompositionLocalProvider(
    LocalAppLanguage provides selectedLanguage,
    LocalAppStrings provides strings,
    LocalLayoutDirection provides layoutDirection,
  ) {
    ZynexTheme {
      val navController = rememberNavController()
      val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
      val scope = rememberCoroutineScope()
      val backStackEntry by navController.currentBackStackEntryAsState()
      val currentRoute = backStackEntry?.destination?.route

      val apiKeyViewModel: ApiKeyViewModel = viewModel(
        factory = ApiKeyViewModel.Factory(
          container.geminiRepository,
          container.preferencesRepository,
          container.connectivityChecker,
        ),
      )
      val chatViewModel: ChatViewModel = viewModel(
        factory = ChatViewModel.Factory(
          container.chatHistoryRepository,
          container.geminiRepository,
          container.preferencesRepository,
          container.connectivityChecker,
        ),
      )
      val imageStudioViewModel: ImageStudioViewModel = viewModel(
        factory = ImageStudioViewModel.Factory(
          container.geminiRepository,
          container.preferencesRepository,
          container.connectivityChecker,
        ),
      )
      val imageUploadViewModel: ImageUploadViewModel = viewModel(
        factory = ImageUploadViewModel.Factory(
          container.geminiRepository,
          container.preferencesRepository,
          container.connectivityChecker,
        ),
      )
      val settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory(
          container.preferencesRepository,
          container.chatHistoryRepository,
        ),
      )

      val drawerEnabled = currentRoute == ZynexRoutes.HOME

      ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = drawerEnabled,
        drawerContent = {
          ZynexDrawerContent(
            currentRoute = currentRoute,
            onNavigate = { targetRoute ->
              scope.launch { drawerState.close() }
              when {
                targetRoute == ZynexRoutes.HOME -> {
                  navController.popBackStack(ZynexRoutes.HOME, inclusive = false)
                }
                targetRoute.startsWith("ai_chat") -> {
                  chatViewModel.startNewChat()
                  navController.navigate(targetRoute)
                }
                else -> {
                  navController.navigate(targetRoute)
                }
              }
            },
          )
        },
      ) {
        NavHost(
          navController = navController,
          startDestination = ZynexRoutes.SPLASH,
        ) {
          composable(ZynexRoutes.SPLASH) {
            SplashScreen(
              hasSavedKey = hasSavedKey,
              onNavigateToWelcome = {
                navController.navigate(ZynexRoutes.WELCOME) {
                  popUpTo(ZynexRoutes.SPLASH) { inclusive = true }
                }
              },
              onNavigateToHome = {
                navController.navigate(ZynexRoutes.HOME) {
                  popUpTo(ZynexRoutes.SPLASH) { inclusive = true }
                }
              },
            )
          }

          composable(ZynexRoutes.WELCOME) {
            WelcomeScreen(
              onGetStarted = {
                navController.navigate(ZynexRoutes.API_KEY_SETUP)
              },
            )
          }

          composable(ZynexRoutes.API_KEY_SETUP) {
            val canGoBack = navController.previousBackStackEntry != null
            ApiKeySetupScreen(
              viewModel = apiKeyViewModel,
              canNavigateBack = canGoBack,
              onNavigateBack = { navController.popBackStack() },
              onVerifiedSuccess = {
                imageStudioViewModel.checkFreeImageModelAvailability()
                navController.navigate(ZynexRoutes.HOME) {
                  popUpTo(0) { inclusive = true }
                }
              },
            )
          }

          composable(ZynexRoutes.HOME) {
            HomeScreen(
              hasApiKey = hasSavedKey == true,
              activeModel = activeModel,
              onOpenDrawer = { scope.launch { drawerState.open() } },
              onOpenChat = {
                chatViewModel.startNewChat()
                navController.navigate(ZynexRoutes.aiChat())
              },
              onOpenImageGenerator = { navController.navigate(ZynexRoutes.IMAGE_GENERATOR) },
              onOpenImageUpload = { navController.navigate(ZynexRoutes.IMAGE_UPLOAD) },
              onOpenApiKeyManagement = { navController.navigate(ZynexRoutes.API_KEY_MANAGEMENT) },
            )
          }

          composable(
            route = ZynexRoutes.AI_CHAT_PATTERN,
            arguments = listOf(
              navArgument("conversationId") {
                type = NavType.LongType
                defaultValue = -1L
              },
            ),
          ) { entry ->
            val convId = entry.arguments?.getLong("conversationId") ?: -1L
            AiChatScreen(
              viewModel = chatViewModel,
              conversationId = convId,
              onNavigateBack = { navController.popBackStack() },
              onOpenHistory = { navController.navigate(ZynexRoutes.CHAT_HISTORY) },
            )
          }

          composable(ZynexRoutes.IMAGE_GENERATOR) {
            ImageStudioScreen(
              viewModel = imageStudioViewModel,
              onNavigateBack = { navController.popBackStack() },
            )
          }

          composable(ZynexRoutes.IMAGE_UPLOAD) {
            ImageUploadScreen(
              viewModel = imageUploadViewModel,
              onNavigateBack = { navController.popBackStack() },
            )
          }

          composable(ZynexRoutes.CHAT_HISTORY) {
            ChatHistoryScreen(
              viewModel = chatViewModel,
              onNavigateBack = { navController.popBackStack() },
              onOpenConversation = { convId ->
                navController.navigate(ZynexRoutes.aiChat(convId))
              },
            )
          }

          composable(ZynexRoutes.GENERATED_IMAGES) {
            GeneratedImagesScreen(
              viewModel = imageStudioViewModel,
              onNavigateBack = { navController.popBackStack() },
              onOpenImageStudio = { navController.navigate(ZynexRoutes.IMAGE_GENERATOR) },
            )
          }

          composable(ZynexRoutes.API_KEY_MANAGEMENT) {
            ApiKeyManagementScreen(
              viewModel = apiKeyViewModel,
              onNavigateBack = { navController.popBackStack() },
              onOpenKeySetup = { navController.navigate(ZynexRoutes.API_KEY_SETUP) },
            )
          }

          composable(ZynexRoutes.SETTINGS) {
            SettingsScreen(
              viewModel = settingsViewModel,
              isFirebaseConfigured = container.isFirebaseConfigured,
              appCheckProviderName = container.appCheckProviderName,
              onNavigateBack = { navController.popBackStack() },
              onOpenApiKeyManagement = { navController.navigate(ZynexRoutes.API_KEY_MANAGEMENT) },
              onOpenAbout = { navController.navigate(ZynexRoutes.ABOUT) },
            )
          }

          composable(ZynexRoutes.ABOUT) {
            AboutScreen(
              onNavigateBack = { navController.popBackStack() },
            )
          }
        }
      }
    }
  }
}
