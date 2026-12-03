package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.remote.GeminiError
import com.example.localization.LocalAppStrings
import com.example.ui.components.CyberBackground
import com.example.ui.components.CyberGradientButton
import com.example.ui.components.CyberOutlinedButton
import com.example.ui.components.CyberTopBar
import com.example.ui.components.GlassCard
import com.example.ui.components.NoInternetCard
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.CyanSoft
import com.example.ui.theme.CyberError
import com.example.ui.theme.CyberErrorContainer
import com.example.ui.theme.CyberSuccess
import com.example.ui.theme.CyberWarning
import com.example.ui.theme.CyberWarningContainer
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorderBlue
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.SurfaceNavyElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.GeneratedImageItem
import com.example.ui.viewmodel.ImageAspectRatioOption
import com.example.ui.viewmodel.ImageGenAvailability
import com.example.ui.viewmodel.ImageStudioViewModel
import com.example.ui.viewmodel.ImageStyleOption
import com.example.utils.toLocalizedMessage

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImageStudioScreen(
  viewModel: ImageStudioViewModel,
  onNavigateBack: () -> Unit,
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

  fun requestDownload(itemId: String) {
    if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.WRITE_EXTERNAL_STORAGE,
      ) == PackageManager.PERMISSION_GRANTED
      if (granted) {
        viewModel.downloadImage(context, itemId)
      } else {
        pendingDownloadId = itemId
        storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
      }
    } else {
      viewModel.downloadImage(context, itemId)
    }
  }

  val avail = uiState.availability
  val isFreeGenAvailable = avail is ImageGenAvailability.Available
  val supportsAspectConfig = (avail as? ImageGenAvailability.Available)?.supportsAspectRatio == true

  CyberBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        CyberTopBar(
          title = strings.imageStudioTitle,
          onNavigationClick = onNavigateBack,
        )
      },
    ) { innerPadding ->
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
          .navigationBarsPadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 16.dp)
          .widthIn(max = 640.dp)
          .align(Alignment.TopCenter)
          .testTag("image_studio_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Availability Status Banner (honest free-only verification)
        when (avail) {
          is ImageGenAvailability.Checking -> {
            GlassCard(glowBorder = true) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                CircularProgressIndicator(
                  color = CyanNeon,
                  strokeWidth = 2.5.dp,
                  modifier = Modifier.size(22.dp),
                )
                Text(
                  text = strings.checkingModels,
                  style = MaterialTheme.typography.bodyMedium,
                  color = CyanSoft,
                )
              }
            }
          }
          is ImageGenAvailability.Unavailable -> {
            GlassCard(
              glowBorder = false,
              modifier = Modifier.testTag("image_gen_unavailable_card"),
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .background(CyberWarningContainer, RoundedCornerShape(10.dp))
                    .padding(10.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = CyberWarning,
                    modifier = Modifier.size(22.dp),
                  )
                  Text(
                    text = strings.freeImageGenUnavailableTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = CyberWarning,
                  )
                }
                Text(
                  text = buildString {
                    append(strings.freeImageGenUnavailableBody)
                    if (!avail.reason.isNullOrBlank()) {
                      append("\n\n(${avail.reason})")
                    }
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = TextSecondary,
                )
                CyberOutlinedButton(
                  text = strings.recheckAvailability,
                  onClick = viewModel::checkFreeImageModelAvailability,
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("recheck_image_gen_button"),
                  leadingIcon = {
                    Icon(
                      imageVector = Icons.Default.Refresh,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp),
                    )
                  },
                )
              }
            }
          }
          is ImageGenAvailability.Available -> {
            GlassCard(cornerRadius = 14.dp, contentPadding = PaddingValues(12.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = CyberSuccess, modifier = Modifier.size(18.dp))
                Text(
                  text = "${strings.activeModelLabel}: ${avail.modelName}",
                  style = MaterialTheme.typography.bodySmall,
                  color = CyanSoft,
                )
              }
            }
          }
        }

        if (uiState.isOffline) {
          NoInternetCard(onRetry = viewModel::checkFreeImageModelAvailability)
        }

        // Studio Configuration Card (always visible & ready)
        GlassCard(glowBorder = isFreeGenAvailable) {
          Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            OutlinedTextField(
              value = uiState.prompt,
              onValueChange = viewModel::onPromptChanged,
              label = { Text(strings.promptLabel) },
              placeholder = { Text(strings.promptPlaceholder, color = TextMuted) },
              minLines = 3,
              maxLines = 5,
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyanNeon,
                unfocusedBorderColor = GlassBorderBlue,
                focusedLabelColor = CyanSoft,
                unfocusedLabelColor = TextSecondary,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = CyanNeon,
                focusedContainerColor = SurfaceNavyElevated.copy(alpha = 0.5f),
                unfocusedContainerColor = SurfaceNavy.copy(alpha = 0.5f),
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("image_prompt_input"),
            )

            if (uiState.emptyPromptError) {
              Text(
                text = strings.errorEmptyPrompt,
                style = MaterialTheme.typography.bodySmall,
                color = CyberError,
              )
            }

            // 10 Image Styles
            Text(
              text = strings.styleLabel,
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              ImageStyleOption.entries.forEach { style ->
                CyberSelectionChip(
                  label = style.label,
                  selected = uiState.selectedStyle == style,
                  enabled = true,
                  onClick = { viewModel.onStyleSelected(style) },
                  modifier = Modifier.testTag("style_chip_${style.id}"),
                )
              }
            }

            // Aspect Ratio Selector (respects model capabilities)
            Text(
              text = strings.sizeLabel,
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              ImageAspectRatioOption.entries.forEach { ratio ->
                val ratioSupported = !isFreeGenAvailable || supportsAspectConfig || ratio == ImageAspectRatioOption.SQUARE
                CyberSelectionChip(
                  label = ratio.label,
                  selected = uiState.selectedAspectRatio == ratio,
                  enabled = ratioSupported,
                  onClick = { viewModel.onAspectRatioSelected(ratio) },
                  modifier = Modifier.testTag("size_chip_${ratio.apiValue}"),
                )
              }
            }

            // Quantity Selector (1..4)
            Text(
              text = strings.quantityLabel,
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              listOf(1, 2, 3, 4).forEach { qty ->
                CyberSelectionChip(
                  label = "$qty",
                  selected = uiState.selectedQuantity == qty,
                  enabled = true,
                  onClick = { viewModel.onQuantitySelected(qty) },
                  modifier = Modifier.testTag("qty_chip_$qty"),
                )
              }
            }

            uiState.error?.let { err ->
              if (!uiState.isOffline && err !is GeminiError.ImageGenUnavailable) {
                Text(
                  text = err.toLocalizedMessage(strings),
                  style = MaterialTheme.typography.bodySmall,
                  color = CyberError,
                  modifier = Modifier
                    .fillMaxWidth()
                    .background(CyberErrorContainer, RoundedCornerShape(10.dp))
                    .padding(10.dp),
                )
              }
            }

            if (uiState.isGenerating) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                CircularProgressIndicator(
                  color = CyanNeon,
                  strokeWidth = 2.5.dp,
                  modifier = Modifier.size(22.dp),
                )
                Text(
                  text = strings.generatingImages,
                  style = MaterialTheme.typography.bodyMedium,
                  color = CyanSoft,
                )
              }
            }

            // Only active when a supported free model is verified available
            if (isFreeGenAvailable) {
              CyberGradientButton(
                text = strings.generateButton,
                enabled = !uiState.isGenerating,
                onClick = viewModel::generateImages,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("generate_images_button"),
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = DeepNavy,
                    modifier = Modifier.size(20.dp),
                  )
                },
              )
            }
          }
        }

        // Manual Save Notice
        GlassCard(cornerRadius = 14.dp, contentPadding = PaddingValues(12.dp)) {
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

        // Preview Results (manual Download per image)
        uiState.generatedImages.forEach { item ->
          GeneratedImagePreviewCard(
            item = item,
            onDownload = { requestDownload(item.id) },
          )
        }
      }
    }
  }
}

@Composable
fun GeneratedImagePreviewCard(
  item: GeneratedImageItem,
  onDownload: () -> Unit,
) {
  val strings = LocalAppStrings.current
  GlassCard(glowBorder = true) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "${item.styleLabel} • ${item.aspectRatio}",
          style = MaterialTheme.typography.labelMedium,
          color = CyanSoft,
        )
        Text(
          text = if (item.isSavedToGallery) strings.savedToGalleryBadge else strings.sessionPreviewBadge,
          style = MaterialTheme.typography.labelSmall,
          color = if (item.isSavedToGallery) CyberSuccess else TextSecondary,
        )
      }

      Image(
        bitmap = item.bitmap.asImageBitmap(),
        contentDescription = item.prompt,
        contentScale = ContentScale.Fit,
        modifier = Modifier
          .fillMaxWidth()
          .height(280.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(DeepNavy),
      )

      Text(
        text = item.prompt,
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary,
      )

      CyberGradientButton(
        text = if (item.isSavedToGallery) strings.downloadedSuccess else strings.downloadButton,
        enabled = !item.isSaving && !item.isSavedToGallery,
        onClick = onDownload,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("download_generated_image_${item.id}"),
        leadingIcon = {
          if (item.isSaving) {
            CircularProgressIndicator(
              color = DeepNavy,
              strokeWidth = 2.dp,
              modifier = Modifier.size(18.dp),
            )
          } else {
            Icon(
              imageVector = if (item.isSavedToGallery) Icons.Default.CheckCircle else Icons.Default.Download,
              contentDescription = strings.downloadButton,
              tint = DeepNavy,
              modifier = Modifier.size(18.dp),
            )
          }
        },
      )
    }
  }
}

@Composable
private fun CyberSelectionChip(
  label: String,
  selected: Boolean,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bg = when {
    !enabled -> SurfaceNavy.copy(alpha = 0.35f)
    selected -> ElectricBlue.copy(alpha = 0.28f)
    else -> SurfaceNavy
  }
  val border = when {
    !enabled -> GlassBorderBlue.copy(alpha = 0.2f)
    selected -> CyanNeon
    else -> GlassBorderBlue
  }
  Box(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(12.dp))
      .background(bg)
      .border(1.dp, border, RoundedCornerShape(12.dp))
      .clickable(enabled = enabled, onClick = onClick)
      .padding(horizontal = 14.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = when {
        !enabled -> TextMuted
        selected -> CyanSoft
        else -> TextSecondary
      },
    )
  }
}
