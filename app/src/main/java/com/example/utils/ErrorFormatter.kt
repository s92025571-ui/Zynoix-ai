package com.example.utils

import com.example.data.remote.GeminiError
import com.example.localization.AppStrings

fun GeminiError.toLocalizedMessage(strings: AppStrings): String = when (this) {
  GeminiError.NoInternet -> strings.noInternetBody
  GeminiError.MissingApiKey -> strings.noKeyConfigured
  is GeminiError.InvalidApiKey -> {
    if (details.isNullOrBlank()) strings.errorInvalidKey
    else "${strings.errorInvalidKey}\n($details)"
  }
  is GeminiError.QuotaExceeded -> {
    if (details.isNullOrBlank()) strings.errorQuotaExceeded
    else "${strings.errorQuotaExceeded}\n($details)"
  }
  is GeminiError.ModelUnavailable -> {
    if (details.isNullOrBlank()) strings.errorModelUnavailable
    else "${strings.errorModelUnavailable}\n($details)"
  }
  GeminiError.NetworkTimeout -> strings.errorNetworkTimeout
  is GeminiError.ServerError -> {
    if (details.isNullOrBlank()) "${strings.errorServer} (HTTP $code)"
    else "${strings.errorServer} (HTTP $code)\n($details)"
  }
  is GeminiError.ImageGenUnavailable -> "${strings.freeImageGenUnavailableBody}\n($reason)"
  is GeminiError.Unknown -> details ?: strings.errorUnknown
}
