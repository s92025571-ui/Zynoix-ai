# ZYNEX AI

**Developer:** Muhammad Abid Ai App Developer  
**Platform:** Android (Kotlin + Jetpack Compose + Material 3)  
**Theme:** Fixed Dark Cyber Blue  
**AI Model Architecture:** Google Gemini REST API — Bring Your Own Key (BYOK)

## Free-Only & BYOK Policy
- **100% Free App:** ZYNEX AI has no subscriptions, no premium tiers, no ads, and no payment gateways.
- **Bring Your Own Key (BYOK):** Every user supplies their own Google Gemini API key from [Google AI Studio](https://aistudio.google.com/apikey).
- **Google Free-Tier Quotas:** Google's free Gemini API access enforces rate limits (RPM/TPM), daily quotas, model restrictions, and regional availability conditions. ZYNEX AI never advertises unlimited free AI access.

## Features
- **Animated Cyber Blue Splash & Welcome Flow:** 3D animated glowing AI Orb (`CyberOrb`), glassmorphic cards, and first-launch onboarding.
- **API Key Setup & Management:** Step-by-step Google AI Studio guide, live verification against `v1beta/models`, masked key display, replacement, and deletion.
- **Android Keystore Encryption:** API keys are encrypted via `AndroidKeyStore` (`AES/GCM/NoPadding`) and persisted in Jetpack DataStore Preferences—never in plain-text `SharedPreferences`, logs, or Firebase.
- **AI Chat:** Direct Gemini chat with Electric Blue user bubbles, Cyan AI cards, typing animation, local Room SQLite persistence, copy, regenerate, Photo Picker image attachments, Voice Input (`SpeechRecognizer` / `RecognizerIntent`), and Voice Output (`TextToSpeech` with stop control).
- **Image Upload & Analysis:** Select via zero-permission Android Photo Picker or capture via Camera (`FileProvider`), analyze image, and ask custom vision Q&A.
- **Advanced Image Studio:** 10 art styles, 4 aspect ratios, 1–4 quantity selector, and manual **Download** saving via Scoped Storage (`MediaStore` -> `Pictures/ZYNEX AI`). Verifies genuine free-tier Gemini image model availability before enabling generation and never uses paid models or fake placeholders.
- **Multilingual Interface:** English, Urdu (`اردو` with automatic RTL layout), and Roman Urdu (Latin script).

## Security Notice
Client-side API keys are encrypted with Android Keystore (`AES-256-GCM`) and transmitted solely over HTTPS via the `x-goog-api-key` header to `generativelanguage.googleapis.com`. However, as on any mobile platform, client-side API keys cannot be guaranteed completely secret on a rooted or compromised device.

## Firebase & App Check Configuration (Optional / One-Time Console Setup)
ZYNEX AI is **Firebase-ready** and uses Firebase App Check without proxying Gemini AI requests through Firebase:
- **Debug builds (`debugImplementation`)** use `DebugAppCheckProviderFactory`.
- **Release builds (`releaseImplementation`)** use `PlayIntegrityAppCheckProviderFactory` (the debug provider is excluded from release builds).
- Core BYOK Gemini features and local Room chat history work even if `google-services.json` is not present.
- `app/build.gradle.kts` configures `MissingGoogleServicesStrategy.WARN` (and `gradle.properties` enables `googleServices.missing.passthrough=true`), so builds without `google-services.json` log a non-fatal warning (`File google-services.json is missing`) and still succeed for local/CI BYOK builds without inventing credentials.

To connect your own Firebase project:
1. Open the [Firebase Console](https://console.firebase.google.com/) and create/select a project.
2. Register an Android app with package name `com.aistudio.zynexai.kzmprx` and add your debug/release SHA-1 and SHA-256 fingerprints.
3. Download `google-services.json` and place it at `app/google-services.json` (gitignored by default—do not commit private credentials).
4. In Firebase Console -> **App Check**, register your Android app with **Play Integrity**.
5. For local debug testing, copy the debug secret logged by `DebugAppCheckProviderFactory` in Logcat and register it under **App Check -> Manage debug tokens** in Firebase Console.

## Building APK / AAB Locally
Requires **JDK 21** (required by Android SDK 36 and Robolectric `@Config(sdk = [36])` tests):
```bash
# Run unit & Robolectric tests
./gradlew testDebugUnitTest

# Build Debug APK
./gradlew assembleDebug

# Build Release APK / AAB (configure release signing credentials via environment variables)
./gradlew assembleRelease
./gradlew bundleRelease
```

*(In AI Studio container environments, invoke `gradle` directly instead of `./gradlew`.)*
