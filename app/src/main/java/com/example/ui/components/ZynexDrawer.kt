package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.localization.LocalAppStrings
import com.example.navigation.ZynexRoutes
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.CyanSoft
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorderBlue
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

data class DrawerMenuItem(
  val route: String,
  val label: String,
  val icon: ImageVector,
  val testTag: String,
)

@Composable
fun ZynexDrawerContent(
  currentRoute: String?,
  onNavigate: (String) -> Unit,
) {
  val strings = LocalAppStrings.current
  val items = listOf(
    DrawerMenuItem(ZynexRoutes.HOME, strings.menuHome, Icons.Default.Home, "drawer_home"),
    DrawerMenuItem(ZynexRoutes.aiChat(), strings.menuAiChat, Icons.AutoMirrored.Filled.Chat, "drawer_ai_chat"),
    DrawerMenuItem(ZynexRoutes.IMAGE_GENERATOR, strings.menuImageGenerator, Icons.Default.AutoAwesome, "drawer_image_generator"),
    DrawerMenuItem(ZynexRoutes.IMAGE_UPLOAD, strings.menuImageUpload, Icons.Default.ImageSearch, "drawer_image_upload"),
    DrawerMenuItem(ZynexRoutes.CHAT_HISTORY, strings.menuChatHistory, Icons.Default.History, "drawer_chat_history"),
    DrawerMenuItem(ZynexRoutes.GENERATED_IMAGES, strings.menuGeneratedImages, Icons.Default.Collections, "drawer_generated_images"),
    DrawerMenuItem(ZynexRoutes.API_KEY_MANAGEMENT, strings.menuApiKeyManagement, Icons.Default.Key, "drawer_api_key_management"),
    DrawerMenuItem(ZynexRoutes.SETTINGS, strings.menuSettings, Icons.Default.Settings, "drawer_settings"),
    DrawerMenuItem(ZynexRoutes.ABOUT, strings.menuAbout, Icons.Default.Info, "drawer_about"),
  )

  ModalDrawerSheet(
    drawerContainerColor = MidnightNavy,
    drawerContentColor = TextPrimary,
    modifier = Modifier
      .width(304.dp)
      .fillMaxHeight()
      .border(1.dp, GlassBorderBlue, RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxHeight()
        .background(
          Brush.verticalGradient(colors = listOf(SurfaceNavy, DeepNavy)),
        )
        .safeDrawingPadding()
        .verticalScroll(rememberScrollState())
        .padding(vertical = 12.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        CyberOrb(size = 48.dp, isActive = true)
        Column {
          Text(
            text = strings.appName,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
          )
          Text(
            text = strings.tagline,
            style = MaterialTheme.typography.labelSmall,
            color = CyanSoft,
          )
        }
      }

      HorizontalDivider(
        color = ElectricBlue.copy(alpha = 0.25f),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
      )

      items.forEach { item ->
        val selected = when {
          item.route.startsWith("ai_chat") -> currentRoute?.startsWith("ai_chat") == true
          else -> currentRoute == item.route
        }

        NavigationDrawerItem(
          selected = selected,
          onClick = { onNavigate(item.route) },
          icon = {
            Icon(
              imageVector = item.icon,
              contentDescription = item.label,
              tint = if (selected) CyanNeon else TextSecondary,
            )
          },
          label = {
            Text(
              text = item.label,
              style = MaterialTheme.typography.bodyLarge,
              color = if (selected) TextPrimary else TextSecondary,
            )
          },
          colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = ElectricBlue.copy(alpha = 0.22f),
            unselectedContainerColor = Color.Transparent,
            selectedIconColor = CyanNeon,
            unselectedIconColor = TextSecondary,
            selectedTextColor = TextPrimary,
            unselectedTextColor = TextSecondary,
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 3.dp)
            .clip(RoundedCornerShape(14.dp))
            .testTag(item.testTag),
        )
      }

      Spacer(modifier = Modifier.height(16.dp))
      Box(modifier = Modifier.padding(horizontal = 20.dp)) {
        Text(
          text = strings.developerName,
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary.copy(alpha = 0.7f),
        )
      }
    }
  }
}
