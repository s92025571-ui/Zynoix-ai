package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.localization.AppLanguage
import com.example.localization.LocalAppLanguage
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
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.GlassBorderBlue
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.SurfaceNavyElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.ImageUploadViewModel
import com.example.utils.ImageErrorReason
import com.example.utils.ImageStorageUtils
import com.example.utils.toLocalizedMessage
import java.util.Locale

@Composable
fun ImageUploadScreen(
  viewModel: ImageUploadViewModel,
  onNavigateBack: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val currentLang = LocalAppLanguage.current
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current

  val hasCameraFeature = remember {
    context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
  }
  var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
  var isSpeaking by remember { mutableStateOf(false) }
  var ttsReady by remember { mutableStateOf(false) }

  val tts = remember {
    var engine: TextToSpeech? = null
    engine = TextToSpeech(context) { status ->
      if (status == TextToSpeech.SUCCESS) {
        ttsReady = true
        engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
          override fun onStart(utteranceId: String?) {}
          override fun onDone(utteranceId: String?) { isSpeaking = false }
          @Deprecated("Deprecated in Java")
          override fun onError(utteranceId: String?) { isSpeaking = false }
        })
      }
    }
    engine
  }

  DisposableEffect(Unit) {
    onDispose {
      tts.stop()
      tts.shutdown()
    }
  }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    uri?.let { viewModel.onImagePicked(context, it) }
  }

  val takePictureLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.TakePicture(),
  ) { success ->
    val uri = pendingCameraUri
    if (success && uri != null) {
      viewModel.onImagePicked(context, uri)
    }
  }

  val cameraPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) {
      val uri = ImageStorageUtils.createTempCameraUri(context)
      pendingCameraUri = uri
      takePictureLauncher.launch(uri)
    } else {
      Toast.makeText(context, strings.cameraPermissionDenied, Toast.LENGTH_SHORT).show()
    }
  }

  CyberBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        CyberTopBar(
          title = strings.imageUploadTitle,
          onNavigationClick = {
            tts.stop()
            isSpeaking = false
            onNavigateBack()
          },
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
          .testTag("image_upload_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Picker & Camera Action Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          CyberGradientButton(
            text = strings.selectFromGallery,
            onClick = {
              photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
              )
            },
            modifier = Modifier
              .weight(1f)
              .testTag("pick_gallery_button"),
            leadingIcon = {
              Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = DeepNavy, modifier = Modifier.size(18.dp))
            },
          )

          CyberOutlinedButton(
            text = strings.captureWithCamera,
            onClick = {
              if (!hasCameraFeature) {
                Toast.makeText(context, strings.cameraUnavailable, Toast.LENGTH_SHORT).show()
                return@CyberOutlinedButton
              }
              val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA,
              ) == PackageManager.PERMISSION_GRANTED
              if (granted) {
                val uri = ImageStorageUtils.createTempCameraUri(context)
                pendingCameraUri = uri
                takePictureLauncher.launch(uri)
              } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
              }
            },
            modifier = Modifier
              .weight(1f)
              .testTag("capture_camera_button"),
            leadingIcon = {
              Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            },
          )
        }

        // Image Load Error
        uiState.imageLoadError?.let { reason ->
          val msg = if (reason == ImageErrorReason.TOO_LARGE) strings.imageTooLargeError else strings.imageFormatError
          Text(
            text = msg,
            style = MaterialTheme.typography.bodySmall,
            color = CyberError,
            modifier = Modifier
              .fillMaxWidth()
              .background(CyberErrorContainer, RoundedCornerShape(10.dp))
              .padding(12.dp),
          )
        }

        val bitmap = uiState.previewBitmap
        if (bitmap == null) {
          GlassCard(glowBorder = false) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 28.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = Icons.Default.ImageSearch,
                contentDescription = null,
                tint = CyanNeon.copy(alpha = 0.7f),
                modifier = Modifier.size(56.dp),
              )
              Text(
                text = strings.noImageSelectedTitle,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                textAlign = TextAlign.Center,
              )
              Text(
                text = strings.noImageSelectedDesc,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center,
              )
            }
          }
        } else {
          // Image Preview + Analyze + Remove
          GlassCard(glowBorder = true) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
              Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = strings.imageUploadTitle,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(250.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(DeepNavy),
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                CyberGradientButton(
                  text = strings.analyzeImage,
                  enabled = !uiState.isAnalyzing,
                  onClick = viewModel::analyzeFullImage,
                  modifier = Modifier
                    .weight(1f)
                    .testTag("analyze_image_button"),
                  leadingIcon = {
                    Icon(Icons.Default.Psychology, contentDescription = null, tint = DeepNavy, modifier = Modifier.size(18.dp))
                  },
                )

                CyberOutlinedButton(
                  text = strings.removeImage,
                  enabled = !uiState.isAnalyzing,
                  onClick = {
                    tts.stop()
                    isSpeaking = false
                    viewModel.removeImage()
                  },
                  borderColor = CyberError.copy(alpha = 0.65f),
                  contentColor = CyberError,
                  modifier = Modifier.testTag("remove_image_button"),
                  leadingIcon = {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                  },
                )
              }

              // Ask Questions About Image
              OutlinedTextField(
                value = uiState.questionInput,
                onValueChange = viewModel::onQuestionChanged,
                label = { Text(strings.askAboutImageLabel) },
                placeholder = { Text(strings.askAboutImageHint, color = TextMuted) },
                maxLines = 3,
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
                  .testTag("image_question_input"),
              )

              CyberOutlinedButton(
                text = strings.askQuestionButton,
                enabled = !uiState.isAnalyzing && uiState.questionInput.isNotBlank(),
                onClick = viewModel::askQuestionAboutImage,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("ask_image_question_button"),
                leadingIcon = {
                  Icon(Icons.Default.QuestionAnswer, contentDescription = null, modifier = Modifier.size(18.dp))
                },
              )
            }
          }
        }

        if (uiState.isAnalyzing) {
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
              Text(text = strings.thinking, style = MaterialTheme.typography.bodyMedium, color = CyanSoft)
            }
          }
        }

        if (uiState.isOffline) {
          NoInternetCard(onRetry = viewModel::analyzeFullImage)
        } else {
          uiState.apiError?.let { err ->
            Text(
              text = err.toLocalizedMessage(strings),
              style = MaterialTheme.typography.bodySmall,
              color = CyberError,
              modifier = Modifier
                .fillMaxWidth()
                .background(CyberErrorContainer, RoundedCornerShape(10.dp))
                .padding(12.dp),
            )
          }
        }

        // Analysis Result
        uiState.analysisResult?.let { result ->
          GlassCard(glowBorder = true) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = strings.analysisResultTitle,
                  style = MaterialTheme.typography.titleMedium,
                  color = CyanNeon,
                )
                Row {
                  IconButton(
                    onClick = {
                      clipboardManager.setText(AnnotatedString(result))
                      Toast.makeText(context, strings.copiedToClipboard, Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = strings.copy, tint = CyanSoft)
                  }
                  IconButton(
                    onClick = {
                      if (isSpeaking) {
                        tts.stop()
                        isSpeaking = false
                      } else if (ttsReady) {
                        tts.language = if (currentLang == AppLanguage.URDU) Locale("ur") else Locale.US
                        isSpeaking = true
                        tts.speak(result, TextToSpeech.QUEUE_FLUSH, null, "vision_result")
                      }
                    },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(
                      imageVector = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                      contentDescription = if (isSpeaking) strings.stopSpeaking else strings.readAloud,
                      tint = if (isSpeaking) CyberError else CyanNeon,
                    )
                  }
                }
              }

              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .background(DeepNavy.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                  .padding(14.dp),
              ) {
                Text(
                  text = result,
                  style = MaterialTheme.typography.bodyLarge,
                  color = TextPrimary,
                )
              }
            }
          }
        }
      }
    }
  }
}
