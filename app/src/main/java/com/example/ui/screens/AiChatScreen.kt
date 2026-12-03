package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import coil.compose.AsyncImage
import com.example.data.local.MessageEntity
import com.example.localization.AppLanguage
import com.example.localization.LocalAppLanguage
import com.example.localization.LocalAppStrings
import com.example.ui.components.CyberBackground
import com.example.ui.components.CyberOrb
import com.example.ui.components.CyberTopBar
import com.example.ui.components.GlassCard
import com.example.ui.components.NoInternetCard
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.CyanSoft
import com.example.ui.theme.CyberError
import com.example.ui.theme.CyberErrorContainer
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueDark
import com.example.ui.theme.GlassBorderBlue
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.SurfaceNavyElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.ChatViewModel
import com.example.utils.ImageErrorReason
import com.example.utils.toLocalizedMessage
import java.util.Locale

@Composable
fun AiChatScreen(
  viewModel: ChatViewModel,
  conversationId: Long,
  onNavigateBack: () -> Unit,
  onOpenHistory: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val currentLang = LocalAppLanguage.current
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val messages by viewModel.messages.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  val listState = rememberLazyListState()

  var isListening by remember { mutableStateOf(false) }
  var speakingMessageId by remember { mutableStateOf<Long?>(null) }

  LaunchedEffect(conversationId) {
    if (conversationId > 0L) {
      viewModel.openConversation(conversationId)
    }
  }

  LaunchedEffect(messages.size, uiState.isSending) {
    if (messages.isNotEmpty()) {
      listState.animateScrollToItem(messages.lastIndex)
    }
  }

  // Android Text-to-Speech lifecycle
  var ttsReady by remember { mutableStateOf(false) }
  val tts = remember {
    var engine: TextToSpeech? = null
    engine = TextToSpeech(context) { status ->
      if (status == TextToSpeech.SUCCESS) {
        ttsReady = true
        engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
          override fun onStart(utteranceId: String?) {}
          override fun onDone(utteranceId: String?) {
            speakingMessageId = null
          }
          @Deprecated("Deprecated in Java")
          override fun onError(utteranceId: String?) {
            speakingMessageId = null
          }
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

  // Android SpeechRecognizer + RecognizerIntent fallback
  val speechRecognizer = remember {
    if (SpeechRecognizer.isRecognitionAvailable(context)) {
      SpeechRecognizer.createSpeechRecognizer(context)
    } else null
  }

  DisposableEffect(speechRecognizer) {
    onDispose {
      speechRecognizer?.destroy()
    }
  }

  val recognizerIntentLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult(),
  ) { result ->
    isListening = false
    if (result.resultCode == Activity.RESULT_OK) {
      val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
      val text = matches?.firstOrNull()
      if (!text.isNullOrBlank()) {
        viewModel.appendRecognizedSpeech(text)
      }
    }
  }

  fun startSpeechRecognition() {
    val langTag = if (currentLang == AppLanguage.URDU) "ur-PK" else "en-US"
    if (speechRecognizer != null) {
      speechRecognizer.setRecognitionListener(object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) { isListening = true }
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() { isListening = false }
        override fun onError(error: Int) { isListening = false }
        override fun onResults(results: Bundle?) {
          isListening = false
          val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
          if (!spoken.isNullOrBlank()) {
            viewModel.appendRecognizedSpeech(spoken)
          }
        }
        override fun onPartialResults(partialResults: Bundle?) {}
        override fun onEvent(eventType: Int, params: Bundle?) {}
      })
      val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
      }
      speechRecognizer.startListening(intent)
    } else {
      val fallbackIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
      }
      runCatching {
        isListening = true
        recognizerIntentLauncher.launch(fallbackIntent)
      }.onFailure {
        isListening = false
        Toast.makeText(context, strings.voiceUnavailable, Toast.LENGTH_SHORT).show()
      }
    }
  }

  val micPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) {
      startSpeechRecognition()
    } else {
      Toast.makeText(context, strings.micPermissionDenied, Toast.LENGTH_SHORT).show()
    }
  }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    uri?.let { viewModel.attachImage(context, it) }
  }

  CyberBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        CyberTopBar(
          title = strings.menuAiChat,
          onNavigationClick = {
            tts.stop()
            speakingMessageId = null
            onNavigateBack()
          },
          actions = {
            IconButton(
              onClick = {
                tts.stop()
                speakingMessageId = null
                viewModel.startNewChat()
              },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("new_chat_button"),
            ) {
              Icon(
                imageVector = Icons.Default.AddComment,
                contentDescription = strings.newChat,
                tint = CyanNeon,
              )
            }
            IconButton(
              onClick = onOpenHistory,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("open_history_button"),
            ) {
              Icon(
                imageVector = Icons.Default.History,
                contentDescription = strings.chatHistoryTitle,
                tint = CyanSoft,
              )
            }
          },
        )
      },
    ) { innerPadding ->
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
          .imePadding()
          .navigationBarsPadding()
          .testTag("ai_chat_screen"),
      ) {
        // Chat Message List
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth(),
        ) {
          if (messages.isEmpty() && !uiState.isSending) {
            Column(
              modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              CyberOrb(size = 132.dp, isActive = true)
              Spacer(modifier = Modifier.height(20.dp))
              Text(
                text = strings.chatEmptyTitle,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                textAlign = TextAlign.Center,
              )
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = strings.chatEmptyHint,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center,
              )
            }
          } else {
            LazyColumn(
              state = listState,
              contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
              modifier = Modifier.fillMaxSize(),
            ) {
              itemsIndexed(messages, key = { _, msg -> msg.id }) { index, msg ->
                val isLastModel = msg.role == "model" && index == messages.lastIndex
                if (msg.role == "user") {
                  UserChatBubble(message = msg)
                } else {
                  AssistantChatCard(
                    message = msg,
                    isSpeaking = speakingMessageId == msg.id,
                    showRegenerate = isLastModel && !uiState.isSending,
                    onCopy = {
                      clipboardManager.setText(AnnotatedString(msg.content))
                      Toast.makeText(context, strings.copiedToClipboard, Toast.LENGTH_SHORT).show()
                    },
                    onRegenerate = {
                      tts.stop()
                      speakingMessageId = null
                      viewModel.regenerateLastResponse(context)
                    },
                    onToggleSpeak = {
                      if (speakingMessageId == msg.id) {
                        tts.stop()
                        speakingMessageId = null
                      } else if (ttsReady) {
                        val targetLocale = if (currentLang == AppLanguage.URDU) Locale("ur") else Locale.US
                        tts.language = targetLocale
                        speakingMessageId = msg.id
                        tts.speak(msg.content, TextToSpeech.QUEUE_FLUSH, null, "msg_${msg.id}")
                      }
                    },
                  )
                }
              }

              if (uiState.isSending) {
                item(key = "typing_indicator") {
                  TypingIndicatorBubble(label = strings.thinking)
                }
              }
            }
          }
        }

        // Error or Offline Banner
        if (uiState.isOffline) {
          Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
            NoInternetCard(onRetry = viewModel::sendMessage)
          }
        } else if (uiState.error != null || uiState.imageAttachmentError != null) {
          val errText = when {
            uiState.imageAttachmentError == ImageErrorReason.TOO_LARGE -> strings.imageTooLargeError
            uiState.imageAttachmentError == ImageErrorReason.UNSUPPORTED_FORMAT -> strings.imageFormatError
            uiState.error != null -> uiState.error!!.toLocalizedMessage(strings)
            else -> strings.errorUnknown
          }
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 6.dp)
              .background(CyberErrorContainer, RoundedCornerShape(12.dp))
              .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = errText,
              style = MaterialTheme.typography.bodySmall,
              color = CyberError,
              modifier = Modifier.weight(1f),
            )
            IconButton(
              onClick = viewModel::dismissError,
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(Icons.Default.Close, contentDescription = strings.cancel, tint = CyberError)
            }
          }
        }

        // Listening Indicator
        AnimatedVisibility(visible = isListening) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .background(ElectricBlue.copy(alpha = 0.2f))
              .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Default.Mic, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(18.dp))
            Text(text = strings.listeningNow, style = MaterialTheme.typography.bodySmall, color = CyanSoft)
          }
        }

        // Attached Image Preview Chip
        uiState.attachedImage?.let { attached ->
          Row(
            modifier = Modifier
              .padding(horizontal = 16.dp, vertical = 6.dp)
              .background(SurfaceNavy, RoundedCornerShape(14.dp))
              .border(1.dp, CyanNeon.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
              .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Image(
              bitmap = attached.previewBitmap.asImageBitmap(),
              contentDescription = strings.attachImage,
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(10.dp)),
            )
            Text(
              text = strings.attachImage,
              style = MaterialTheme.typography.bodySmall,
              color = CyanSoft,
              modifier = Modifier.weight(1f),
            )
            IconButton(
              onClick = viewModel::removeAttachedImage,
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = strings.removeAttachment,
                tint = TextSecondary,
              )
            }
          }
        }

        // Bottom Composer Bar
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(MidnightNavy.copy(alpha = 0.94f))
            .border(1.dp, GlassBorderBlue, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          IconButton(
            onClick = {
              photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
              )
            },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("chat_attach_image_button"),
          ) {
            Icon(
              imageVector = Icons.Default.Image,
              contentDescription = strings.attachImage,
              tint = CyanSoft,
            )
          }

          IconButton(
            onClick = {
              if (isListening && speechRecognizer != null) {
                speechRecognizer.stopListening()
                isListening = false
              } else {
                val granted = ContextCompat.checkSelfPermission(
                  context,
                  Manifest.permission.RECORD_AUDIO,
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                  startSpeechRecognition()
                } else {
                  micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
              }
            },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("chat_voice_input_button"),
          ) {
            Icon(
              imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
              contentDescription = strings.voiceInput,
              tint = if (isListening) CyberError else CyanNeon,
            )
          }

          OutlinedTextField(
            value = uiState.inputText,
            onValueChange = viewModel::onInputChanged,
            placeholder = { Text(strings.typeMessageHint, color = TextMuted) },
            maxLines = 4,
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = CyanNeon,
              unfocusedBorderColor = GlassBorderBlue,
              focusedTextColor = TextPrimary,
              unfocusedTextColor = TextPrimary,
              cursorColor = CyanNeon,
              focusedContainerColor = SurfaceNavyElevated.copy(alpha = 0.6f),
              unfocusedContainerColor = SurfaceNavy.copy(alpha = 0.6f),
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("chat_message_input"),
          )

          Box(
            modifier = Modifier
              .size(48.dp)
              .clip(CircleShape)
              .background(
                Brush.linearGradient(colors = listOf(ElectricBlue, CyanNeon)),
              ),
            contentAlignment = Alignment.Center,
          ) {
            IconButton(
              onClick = viewModel::sendMessage,
              enabled = !uiState.isSending && (uiState.inputText.isNotBlank() || uiState.attachedImage != null),
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("chat_send_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = strings.send,
                tint = DeepNavy,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun UserChatBubble(message: MessageEntity) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.End,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 310.dp)
        .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 4.dp, bottomStart = 18.dp, bottomEnd = 18.dp))
        .background(
          Brush.linearGradient(colors = listOf(ElectricBlue, ElectricBlueDark)),
        )
        .border(
          1.dp,
          CyanNeon.copy(alpha = 0.35f),
          RoundedCornerShape(topStart = 18.dp, topEnd = 4.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
        )
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      message.imageUri?.let { uriStr ->
        AsyncImage(
          model = uriStr,
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .clip(RoundedCornerShape(12.dp)),
        )
      }
      Text(
        text = message.content,
        style = MaterialTheme.typography.bodyLarge,
        color = TextPrimary,
      )
    }
  }
}

@Composable
private fun AssistantChatCard(
  message: MessageEntity,
  isSpeaking: Boolean,
  showRegenerate: Boolean,
  onCopy: () -> Unit,
  onRegenerate: () -> Unit,
  onToggleSpeak: () -> Unit,
) {
  val strings = LocalAppStrings.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.Start,
  ) {
    GlassCard(
      glowBorder = true,
      cornerRadius = 18.dp,
      contentPadding = PaddingValues(14.dp),
      modifier = Modifier.widthIn(max = 330.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CyberOrb(size = 24.dp, isActive = false)
          Text(
            text = strings.appName,
            style = MaterialTheme.typography.labelMedium,
            color = CyanNeon,
          )
        }

        Text(
          text = message.content,
          style = MaterialTheme.typography.bodyLarge,
          color = TextPrimary,
        )

        Row(
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = onCopy,
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(
              imageVector = Icons.Default.ContentCopy,
              contentDescription = strings.copy,
              tint = CyanSoft,
              modifier = Modifier.size(18.dp),
            )
          }
          IconButton(
            onClick = onToggleSpeak,
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(
              imageVector = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
              contentDescription = if (isSpeaking) strings.stopSpeaking else strings.readAloud,
              tint = if (isSpeaking) CyberError else CyanNeon,
              modifier = Modifier.size(18.dp),
            )
          }
          if (showRegenerate) {
            IconButton(
              onClick = onRegenerate,
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = strings.regenerate,
                tint = CyanSoft,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TypingIndicatorBubble(label: String) {
  val transition = rememberInfiniteTransition(label = "typing_dots")
  val alpha1 by transition.animateFloat(
    initialValue = 0.25f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
    label = "dot1",
  )
  val alpha2 by transition.animateFloat(
    initialValue = 0.25f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(600, delayMillis = 200), RepeatMode.Reverse),
    label = "dot2",
  )
  val alpha3 by transition.animateFloat(
    initialValue = 0.25f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(600, delayMillis = 400), RepeatMode.Reverse),
    label = "dot3",
  )

  GlassCard(
    glowBorder = true,
    cornerRadius = 18.dp,
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      CyberOrb(size = 28.dp, isActive = true)
      Text(text = label, style = MaterialTheme.typography.bodySmall, color = CyanSoft)
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf(alpha1, alpha2, alpha3).forEach { a ->
          Box(
            modifier = Modifier
              .size(7.dp)
              .alpha(a)
              .clip(CircleShape)
              .background(CyanNeon),
          )
        }
      }
    }
  }
}
