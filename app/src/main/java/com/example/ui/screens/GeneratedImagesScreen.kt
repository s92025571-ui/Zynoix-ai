package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.localization.LocalAppStrings
import com.example.ui.components.CyberBackground
import com.example.ui.components.CyberGradientButton
import com.example.ui.components.CyberTopBar
import com.example.ui.components.GlassCard
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.ImageStudioViewModel

@Composable
fun GeneratedImagesScreen(
  viewModel: ImageStudioViewModel,
  onNavigateBack: () -> Unit,
  onOpenImageStudio: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  var pendingDownloadId by remember { mutableStateOf<String?>(null) }

  val storagePermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    val id = pendingDownloadId
    pendingDownloadId = null
    if (granted && id != null) {
      viewModel.downloadImage(context, id)
    } else if (!granted) {
      Toast.makeText(context, strings.downloadFailed, Toast.LENGTH_SHORT).show()
    }
  }

  LaunchedEffect(uiState.saveFeedbackSuccess) {
    when (uiState.saveFeedbackSuccess) {
      true -> {
        Toast.makeText(context, strings.downloadedSuccess, Toast.LENGTH_SHORT).show()
        viewModel.clearSaveFeedback()
      }
      false -> {
        Toast.makeText(context, strings.downloadFailed, Toast.LENGTH_SHORT).show()
        viewModel.clearSaveFeedback()
      }
      null -> Unit
    }
  }

  CyberBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        CyberTopBar(
          title = strings.generatedImagesTitle,
          onNavigationClick = onNavigateBack,
        )
      },
    ) { innerPadding ->
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
          .navigationBarsPadding()
          .testTag("generated_images_screen"),
      ) {
        GlassCard(
          cornerRadius = 14.dp,
          contentPadding = PaddingValues(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Default.Info, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(18.dp))
            Text(
              text = strings.notAutoSavedNotice,
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
            )
          }
        }

        if (uiState.generatedImages.isEmpty()) {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = Icons.Default.Collections,
              contentDescription = null,
              tint = CyanNeon.copy(alpha = 0.6f),
              modifier = Modifier.size(64.dp),
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
              text = strings.noGeneratedImagesTitle,
              style = MaterialTheme.typography.titleLarge,
              color = TextPrimary,
              textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = strings.noGeneratedImagesDesc,
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
              textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(24.dp))
            CyberGradientButton(
              text = strings.menuImageGenerator,
              onClick = onOpenImageStudio,
              modifier = Modifier.fillMaxWidth(),
            )
          }
        } else {
          LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize(),
          ) {
            items(uiState.generatedImages, key = { it.id }) { item ->
              GeneratedImagePreviewCard(
                item = item,
                onDownload = {
                  if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                    val granted = ContextCompat.checkSelfPermission(
                      context,
                      Manifest.permission.WRITE_EXTERNAL_STORAGE,
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                      viewModel.downloadImage(context, item.id)
                    } else {
                      pendingDownloadId = item.id
                      storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    }
                  } else {
                    viewModel.downloadImage(context, item.id)
                  }
                },
              )
            }
          }
        }
      }
    }
  }
}
