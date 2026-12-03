package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.example.ui.theme.CyberSuccessContainer
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorderBlue
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.SurfaceNavyElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.ApiKeyViewModel
import com.example.utils.toLocalizedMessage

private const val AI_STUDIO_KEY_URL = "https://aistudio.google.com/apikey"

@Composable
fun ApiKeySetupScreen(
  viewModel: ApiKeyViewModel,
  canNavigateBack: Boolean,
  onNavigateBack: () -> Unit,
  onVerifiedSuccess: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current

  CyberBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        if (canNavigateBack) {
          CyberTopBar(
            title = strings.apiKeySetupTitle,
            onNavigationClick = onNavigateBack,
          )
        }
      },
    ) { innerPadding ->
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
          .navigationBarsPadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 16.dp)
          .widthIn(max = 600.dp)
          .align(Alignment.TopCenter)
          .testTag("api_key_setup_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        if (!canNavigateBack) {
          Spacer(modifier = Modifier.height(8.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Key,
              contentDescription = null,
              tint = CyanNeon,
              modifier = Modifier.size(28.dp),
            )
            Text(
              text = strings.apiKeySetupTitle,
              style = MaterialTheme.typography.headlineMedium,
              color = TextPrimary,
            )
          }
        }

        Text(
          text = strings.apiKeySetupSubtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )

        // Step-by-step instructions card
        GlassCard(glowBorder = false) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = strings.apiKeyStep1, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text(text = strings.apiKeyStep2, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text(text = strings.apiKeyStep3, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text(text = strings.apiKeyStep4, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)

            Spacer(modifier = Modifier.height(6.dp))

            CyberOutlinedButton(
              text = strings.openAiStudio,
              onClick = {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(AI_STUDIO_KEY_URL))
                runCatching { context.startActivity(intent) }
              },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("open_ai_studio_button"),
              leadingIcon = {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
              },
            )

            Text(
              text = AI_STUDIO_KEY_URL,
              style = MaterialTheme.typography.labelSmall,
              color = CyanSoft,
            )
          }
        }

        // Clearly labelled fake sample format
        GlassCard {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = strings.sampleKeyLabel,
              style = MaterialTheme.typography.labelMedium,
              color = TextSecondary,
            )
            Text(
              text = strings.sampleKeyValue,
              style = MaterialTheme.typography.labelSmall,
              color = CyanSoft,
              modifier = Modifier
                .fillMaxWidth()
                .background(DeepNavy.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                .padding(10.dp),
            )
          }
        }

        // API Key Input Card
        GlassCard(glowBorder = true) {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
              value = uiState.keyInput,
              onValueChange = viewModel::onKeyInputChanged,
              label = { Text(strings.apiKeyInputLabel) },
              placeholder = { Text(strings.apiKeyPlaceholder, color = TextMuted) },
              singleLine = true,
              visualTransformation = if (uiState.isKeyVisible) {
                VisualTransformation.None
              } else {
                PasswordVisualTransformation()
              },
              keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
              ),
              keyboardActions = KeyboardActions(
                onDone = {
                  viewModel.verifyAndSaveKey {
                    Toast.makeText(context, strings.keyVerifiedSuccess, Toast.LENGTH_SHORT).show()
                    onVerifiedSuccess()
                  }
                },
              ),
              trailingIcon = {
                IconButton(
                  onClick = viewModel::toggleKeyVisibility,
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("toggle_key_visibility_button"),
                ) {
                  Icon(
                    imageVector = if (uiState.isKeyVisible) {
                      Icons.Default.VisibilityOff
                    } else {
                      Icons.Default.Visibility
                    },
                    contentDescription = if (uiState.isKeyVisible) strings.hideKey else strings.showKey,
                    tint = CyanNeon,
                  )
                }
              },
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
                .testTag("api_key_input"),
            )

            if (uiState.emptyInputError) {
              Text(
                text = strings.errorEmptyKey,
                style = MaterialTheme.typography.bodySmall,
                color = CyberError,
              )
            }

            uiState.error?.let { err ->
              if (!uiState.isOfflineError) {
                Text(
                  text = err.toLocalizedMessage(strings),
                  style = MaterialTheme.typography.bodySmall,
                  color = CyberError,
                  modifier = Modifier
                    .fillMaxWidth()
                    .background(CyberErrorContainer, RoundedCornerShape(10.dp))
                    .padding(12.dp)
                    .testTag("api_key_error_text"),
                )
              }
            }

            if (uiState.isVerifying) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                CircularProgressIndicator(
                  color = CyanNeon,
                  strokeWidth = 2.5.dp,
                  modifier = Modifier.size(22.dp),
                )
                Text(
                  text = strings.verifyingKey,
                  style = MaterialTheme.typography.bodyMedium,
                  color = CyanSoft,
                )
              }
            }

            CyberGradientButton(
              text = strings.connectAndVerify,
              enabled = !uiState.isVerifying,
              onClick = {
                viewModel.verifyAndSaveKey {
                  Toast.makeText(context, strings.keyVerifiedSuccess, Toast.LENGTH_SHORT).show()
                  onVerifiedSuccess()
                }
              },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("connect_verify_button"),
            )
          }
        }

        if (uiState.isOfflineError) {
          NoInternetCard(
            onRetry = {
              viewModel.verifyAndSaveKey {
                Toast.makeText(context, strings.keyVerifiedSuccess, Toast.LENGTH_SHORT).show()
                onVerifiedSuccess()
              }
            },
          )
        }

        // Free tier notice & security caveat
        GlassCard {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = strings.freeTierQuotaNotice,
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
            )
            Text(
              text = strings.securityRootedCaveat,
              style = MaterialTheme.typography.bodySmall,
              color = TextMuted,
            )
          }
        }
      }
    }
  }
}

@Composable
fun ApiKeyManagementScreen(
  viewModel: ApiKeyViewModel,
  onNavigateBack: () -> Unit,
  onOpenKeySetup: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val maskedKey by viewModel.maskedKey.collectAsStateWithLifecycle()
  val preferredModel by viewModel.preferredModel.collectAsStateWithLifecycle()
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  var showDeleteDialog by remember { mutableStateOf(false) }

  CyberBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        CyberTopBar(
          title = strings.apiKeyManagementTitle,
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
          .padding(20.dp)
          .widthIn(max = 600.dp)
          .align(Alignment.TopCenter)
          .testTag("api_key_management_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        GlassCard(glowBorder = true) {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = CyanNeon,
                modifier = Modifier.size(22.dp),
              )
              Text(
                text = strings.storedKeyLabel,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
              )
            }

            if (maskedKey != null) {
              Text(
                text = maskedKey!!,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = CyanSoft,
                modifier = Modifier
                  .fillMaxWidth()
                  .background(DeepNavy.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
                  .border(1.dp, ElectricBlue.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                  .padding(14.dp)
                  .testTag("masked_api_key_text"),
              )
              Text(
                text = "${strings.activeModelLabel}: $preferredModel",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
              )
            } else {
              Text(
                text = strings.noKeyConfigured,
                style = MaterialTheme.typography.bodyMedium,
                color = CyberError,
              )
            }

            uiState.verificationSuccessModel?.let { verifiedModel ->
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .background(CyberSuccessContainer, RoundedCornerShape(10.dp))
                  .padding(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.CheckCircle,
                  contentDescription = null,
                  tint = CyberSuccess,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "${strings.keyVerifiedSuccess} ($verifiedModel)",
                  style = MaterialTheme.typography.bodySmall,
                  color = CyberSuccess,
                )
              }
            }

            uiState.error?.let { err ->
              if (!uiState.isOfflineError) {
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

            CyberGradientButton(
              text = strings.replaceKey,
              onClick = onOpenKeySetup,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("replace_key_button"),
              leadingIcon = {
                Icon(
                  imageVector = Icons.Default.Key,
                  contentDescription = null,
                  tint = DeepNavy,
                  modifier = Modifier.size(18.dp),
                )
              },
            )

            if (maskedKey != null) {
              CyberOutlinedButton(
                text = strings.connectAndVerify,
                enabled = !uiState.isVerifying,
                onClick = viewModel::reverifyStoredKey,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = {
                  if (uiState.isVerifying) {
                    CircularProgressIndicator(
                      color = CyanNeon,
                      strokeWidth = 2.dp,
                      modifier = Modifier.size(18.dp),
                    )
                  } else {
                    Icon(
                      imageVector = Icons.Default.Refresh,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                },
              )

              CyberOutlinedButton(
                text = strings.deleteKey,
                onClick = { showDeleteDialog = true },
                borderColor = CyberError.copy(alpha = 0.7f),
                contentColor = CyberError,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("delete_key_button"),
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                },
              )
            }
          }
        }

        if (uiState.isOfflineError) {
          NoInternetCard(onRetry = viewModel::reverifyStoredKey)
        }

        GlassCard {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = strings.freeTierQuotaNotice,
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
            )
            Text(
              text = strings.securityRootedCaveat,
              style = MaterialTheme.typography.bodySmall,
              color = TextMuted,
            )
          }
        }
      }
    }
  }

  if (showDeleteDialog) {
    AlertDialog(
      onDismissRequest = { showDeleteDialog = false },
      containerColor = SurfaceNavy,
      titleContentColor = TextPrimary,
      textContentColor = TextSecondary,
      title = { Text(strings.deleteKeyConfirmTitle) },
      text = { Text(strings.deleteKeyConfirmBody) },
      confirmButton = {
        TextButton(
          onClick = {
            showDeleteDialog = false
            viewModel.deleteKey {
              Toast.makeText(context, strings.keyDeletedToast, Toast.LENGTH_SHORT).show()
            }
          },
        ) {
          Text(strings.confirm, color = CyberError)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteDialog = false }) {
          Text(strings.cancel, color = CyanSoft)
        }
      },
    )
  }
}
