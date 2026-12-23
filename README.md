# AERO Android (`aero-android`)

Native Kotlin + Jetpack Compose (Material 3) client for the **AERO Travel Planner** (`AERO // TRAVEL OS`).

## Backend & Google Auth Integration

- **Backend URL:** `https://aero-backend-muy9.onrender.com/` (override via `-PAERO_API_BASE_URL=...`)
- **Google Sign-In:** Jetpack Credential Manager (`GetSignInWithGoogleOption`) requests a Google ID Token for `BuildConfig.GOOGLE_WEB_CLIENT_ID` and exchanges it via `POST /api/auth/google`.
- **Encrypted Session Persistence:** Returned 7-day AERO JWTs are encrypted at rest via `AndroidKeyStore` (`AES/GCM/NoPadding`) in `AndroidKeystoreSessionStore` and restored automatically on cold launch.

## Implemented Screens & Architecture

- **Design Tokens (`ui/theme/`):** `AeroTheme.colors` (**Midnight Horizon** Dark / **Solar Alabaster** Light), `AeroTheme.spacing` (8dp baseline grid + `48dp` minimum touch targets), `AeroTheme.shapes`, and `AeroTypography`.
- **Core Flows & Screens (`ui/auth/`, `ui/trips/`, `ui/profile/`):**
  - `LoginScreen` & `KyotoDemoPreviewScreen` (Light/Dark tokens, bundled full-color Google badge, read-only Kyoto sample tour)
  - `EmptyTripsScreen`, `TripsDeckScreen` (featured expedition pass + secondary route cards + `✦ Claude` action + avatar profile entry), and `CreateBlankTripSheet`
  - `ByoAiWizardScreen` (`$0` BYO-AI 3-step Redirect/Share/Edit flow with separated `INTERESTS & VIBES` and `BUDGET` categories via `<T> AeroChipCategoryGroup`, tolerant JSON extraction, and recovery prompts)
  - `TripDetailScreen` 5-tab floating workspace (`Trips`, `Plan`, `Map`, `Live`, `Vault`), `TripMapScreen`, `TripLiveScreen`, `TripVaultScreen`, `StopDetailSheet` (`Edit` + `⋯` menu + reorder mode + Undo delete), `GroupPollModals`, and `TripPassAndShareSheets`
  - `ProfileScreen` (`AeroPassportHeroCard`, Google avatar caching via `NetworkAvatarImageLoader`, Privacy & Share Guard, and `SharedPreferencesUserPreferencesRepository`)
- **Extensible Screen-Matched Skeleton Handoffs (`ui/components/AeroSkeletonHandoff.kt` & `AeroSkeleton.kt`):**
  - Strategy + Registry pattern (`AeroHandoffStrategy`, `AeroHandoffRegistry`) paired with `AeroRouteHandoffResolver` (`DefaultAeroRouteHandoffResolver`) so every transition (`AuthHandoff`/`TripsDeck` -> Voyager Deck, `EmptyTrips`, `ProfileSettings`, `ByoAiWizard`, and `TripWorkspace` across `Plan`/`Map`/`Live`/`Vault`) renders destination-matched skeleton cards and headers.
- **Auth, Trips & Network (`domain/`, `data/`, `di/`):** Strategy-based `AuthProviderStrategy`, `RemoteAuthRepository`, `RemoteTripRepository` + `InMemoryTripCacheStore`, Retrofit 3 + `kotlinx.serialization`, OkHttp auth/telemetry interceptors, and `AeroAppContainer`.

## Build & Verification

Open `d:\travel-planner\aero-android` in Android Studio, or run from PowerShell:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"

# Unit tests, instrumentation compilation, lint, and APK build
.\gradlew.bat assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin lintDebug --no-daemon --console=plain

# Connected emulator/device tests (run separately from installDebug)
.\gradlew.bat connectedDebugAndroidTest --no-daemon --console=plain
.\gradlew.bat installDebug --no-daemon --console=plain
```

Releases are built and attached automatically via [release-apk.yml](.github/workflows/release-apk.yml).
