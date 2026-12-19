# AERO Android (`aero-android`)

Native Kotlin + Jetpack Compose (Material 3) client for the **AERO Travel Planner** (`AERO // TRAVEL OS`).

## Backend & Google Auth Integration

- **Backend URL:** `https://aero-backend-muy9.onrender.com/` (override via `-PAERO_API_BASE_URL=...`)
- **Google Sign-In:** Jetpack Credential Manager (`GetSignInWithGoogleOption`) requests a Google ID Token for `BuildConfig.GOOGLE_WEB_CLIENT_ID` and exchanges it via `POST /api/auth/google`.
- **Encrypted Session Persistence:** Returned 7-day AERO JWTs are encrypted at rest via `AndroidKeyStore` (`AES/GCM/NoPadding`) in `AndroidKeystoreSessionStore` and restored automatically on cold launch.

## Architecture & Extensibility

- **Design Tokens (`ui/theme/`):** `AeroTheme.colors` (**Midnight Horizon** Dark / **Solar Alabaster** Light), `AeroTheme.spacing` (8dp baseline grid + 48dp touch targets), `AeroTheme.shapes`, and `AeroTypography`.
- **Reusable Component Kit (`ui/components/`):** `AeroScreenShell`, `AeroStatusTopBar`, `AeroHeroCard`, `AeroFeatureRowCard`, `AeroTicketCard` (`PerforatedTicketShape`), `AeroGlassCard`, `AeroGradientButton`, `AeroSecondaryButton`, `AeroIconPillButton`, `AeroStatusPill`, `AeroTelemetryTag`, `AeroSectionHeader`, and `AeroTicketSkeletonCard`/`AeroRowSkeletonCard`.
- **Extensible Auth & Network (`domain/auth/`, `data/auth/`, `data/network/`, `di/`):** Strategy-based `AuthProviderStrategy` dispatched by `RemoteAuthRepository`, `CredentialManagerGoogleIdTokenClient`, Retrofit 3 + `kotlinx.serialization`, OkHttp auth/telemetry interceptors, and `AeroAppContainer`.

## Build & Test

Open `d:\travel-planner\aero-android` in Android Studio, or run from PowerShell:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin lintDebug
```
