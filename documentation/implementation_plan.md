# UCMeet.Chat Android Implementation Plan

Based on the migration guide (`android-migration-guide.md`) AND actual codebase exploration of
SchildiChat Android Next (commit at clone time, 2026-03-31).

---

## Verification Summary

The migration guide is **largely accurate** but has several gaps and minor inaccuracies
documented below. All file paths verified against the actual codebase.

### Discrepancies Between Migration Guide and Actual Codebase

| # | Guide Says | Reality | Impact |
|---|-----------|---------|--------|
| 1 | `APPLICATION_ID` in `BuildTimeConfig.kt` is used | `APPLICATION_ID` is **commented out** (line 12). Application ID is hardcoded per-flavor in `app/build.gradle.kts` (line 242: `chat.schildi.android`) | Must change in `app/build.gradle.kts`, not `BuildTimeConfig.kt` |
| 2 | Firebase included by default in SC | Firebase is **disabled** in `ModulesConfig.kt` (line 17: `includeFirebase = false`). Only UnifiedPush is enabled | Push strategy differs from guide's assumption |
| 3 | Guide references `sc_app_name` resValue in ApplicationConfig | `sc_app_name` is set per-variant in `app/build.gradle.kts` product flavors (lines 244-257), not in `ApplicationConfig.kt` | Change in `build.gradle.kts` |
| 4 | `METADATA_HOST_REVERSED` described as set to `"de.spiritcroc.riotx"` | Actually `null` in `BuildTimeConfig.kt` (line 19). Falls back to `"io.element.android"` in `app/build.gradle.kts` | Need to set explicitly |
| 5 | Guide implies `NotificationConfig.kt` accent color matches SC green | Actual value is `#FF0A5C7C` (teal blue), not green | Different base to change from |
| 6 | Guide doesn't mention variant XML files | 6 generated variant XML files in `app/src/fdroidSc*/res/values/variant.xml` define per-variant `login_redirect_scheme` via `create_variant_resources.sh` | Script must be updated |
| 7 | Guide says OIDC redirect uses `BuildTimeConfig` | OIDC redirect scheme is defined per build variant in `variant.xml` files and `app/build.gradle.kts` `oidcRedirectSchemeBase` logic | More complex than guide describes |
| 8 | `ApplicationConfig.PRODUCTION_APPLICATION_NAME` not mentioned | Set to `"Element"` — used in user-facing strings | Must change to `"UCMeet.Chat"` |
| 9 | `ApplicationConfig.DESKTOP_APPLICATION_NAME` not mentioned | Set to `"Element"` — used for cross-platform references | Must change to `"UCMeet.Chat"` |

### Files the Migration Guide Missed

| # | File | Purpose | Action Needed |
|---|------|---------|---------------|
| 1 | `features/call/impl/src/main/AndroidManifest.xml` | Call intent filters (separate from main manifest) — contains `call.element.io` host, `element://call` scheme, `io.element.call` scheme | Replace all call URL schemes |
| 2 | `features/call/impl/.../CallIntentDataParser.kt` | Hardcoded `knownHosts = sequenceOf("call.element.io")` | Add `call.ucmeet.org` or replace |
| 3 | `libraries/pushproviders/firebase/src/main/kotlin/.../FirebaseConfig.kt` | Firebase push gateway URL: `https://sygnal.schildi.chat/_matrix/push/v1/notify` | Change to `https://push.ucmeet.org/_matrix/push/v1/notify` |
| 4 | `libraries/pushproviders/unifiedpush/.../UnifiedPushConfig.kt` | UnifiedPush gateway URL: `https://up.schildi.chat/_matrix/push/v1/notify` | Change to `https://push.ucmeet.org/_matrix/push/v1/notify` |
| 5 | `libraries/pushproviders/unifiedpush/.../chat/schildi/unifiedpush/FossFcmDistributor.kt` | FOSS FCM distributor endpoint: `https://up.spiritcroc.de/wpfcm` + VAPID key | Decision point: use own endpoint or disable |
| 6 | `features/preferences/impl/.../about/ElementLegal.kt` | Hardcoded legal URLs (copyright, acceptable use, privacy) — SC has partially overridden these | Replace all URLs |
| 7 | `appconfig/.../LearnMoreConfig.kt` | Help URLs pointing to `element.io/help#*` | Replace with ucmeet.info/support or keep as-is |
| 8 | `appconfig/.../AuthenticationConfig.kt` | `MATRIX_ORG_URL = "https://matrix.org"` — default homeserver fallback | Change to `https://matrix.ucmeet.org` |
| 9 | `features/enterprise/impl-foss/.../DefaultEnterpriseService.kt` | Returns `emptyList()` for `defaultHomeserverList()`, causing fallback to `AuthenticationConfig.MATRIX_ORG_URL` | Either modify this or change `AuthenticationConfig` |
| 10 | `libraries/matrix/api/build.gradle.kts` | Generates BuildConfig for OIDC URIs with SC fallback defaults (`schildi.chat`) | Update fallback URLs |
| 11 | `create_variant_resources.sh` | Generates `variant.xml` files with `chat.schildi.android.*` redirect schemes | Update script for UCMeet schemes |
| 12 | `metadata/en-US/title.txt`, `short_description.txt`, `full_description.txt` | F-Droid / Play Store metadata with "SchildiChat" branding | Rewrite for UCMeet.Chat |
| 13 | `libraries/pushproviders/firebase/src/main/res/values/firebase.xml` | Upstream Element firebase config (overridden by `sc` flavor variant) | Need UCMeet variant or override |

---

## Phase 0: Build Environment Setup

**Goal:** Verify the project builds and runs unmodified.

### Prerequisites

| Requirement | Version | Status |
|------------|---------|--------|
| Java (JBR/OpenJDK) | 21 | Available (JBR-21.0.7) |
| Android SDK | API 36 | Verify via SDK Manager |
| Kotlin | 2.3.10 | Managed by Gradle |
| Gradle | Wrapper (gradlew) | Available |
| Android Studio | Latest stable (Ladybug+) | Recommended for emulator |

### Tasks

| # | Task | Command / File | Notes |
|---|------|---------------|-------|
| 0.1 | Set `ANDROID_HOME` | `export ANDROID_HOME=~/Library/Android/sdk` | Add to shell profile |
| 0.2 | Install SDK 36 | `sdkmanager "platforms;android-36"` | If not already installed |
| 0.3 | Accept licenses | `sdkmanager --licenses` | Required for CI |
| 0.4 | Build debug APK | `./gradlew assembleFdroidScDefaultDebug` | Must succeed before any changes |
| 0.5 | Run on emulator/device | Install and launch | Verify SC loads, can navigate |
| 0.6 | Create private git repo | Set `origin` remote to private repo | `upstream` already set to SC repo |

**Decision Point:** Whether to fetch full git history (`git fetch --unshallow upstream`) for merge tooling or keep shallow clone.

---

## Phase 1: Identity & Application ID (est. ~12h)

**Goal:** All identifiers changed, app is "UCMeet.Chat" internally.

### File Changes

#### 1.1 `app/build.gradle.kts`

| Line(s) | Current Value | Target Value |
|---------|--------------|-------------|
| 46 | `applicationId = "chat.schildi.android"` | `applicationId = "org.ucmeet.UCMeetChat"` |
| 235-236 | `versionCode = 1150`, `versionName = "0.11.0-ex_26_3_3"` | `versionCode = 1`, `versionName = "1.0.0"` |
| 240-246 | `create("default") { applicationId = "chat.schildi.android" ... resValue("string", "sc_app_name", "SchildiChat Next") ... resValue("string", "sc_app_name_launcher", "SchildiNext") }` | `applicationId = "org.ucmeet.UCMeetChat"`, `sc_app_name = "UCMeet.Chat"`, `sc_app_name_launcher = "UCMeet.Chat"` |
| 247-251 | Beta variant (`chat.schildi.next`) | Remove or keep as `org.ucmeet.UCMeetChat.beta` |
| 253-257 | Internal variant (`chat.schildi.next.internal`) | Remove or keep as `org.ucmeet.UCMeetChat.internal` |
| 262-263 | `resValue("string", "app_name", "SchildiChat Next dbg")` | `"UCMeet.Chat dbg"` |
| 267-268 | `resValue("string", "app_name", "SchildiChat Next")` | `"UCMeet.Chat"` |

**Decision Point:** Keep 3 SC variants (default/beta/internal) or simplify to single variant? Recommendation: keep `default` only for now, remove beta/internal to reduce complexity. Can add back later.

#### 1.2 `plugins/src/main/kotlin/config/BuildTimeConfig.kt`

| Line | Current Value | Target Value |
|------|--------------|-------------|
| 13 | `APPLICATION_NAME = "Schildi"` | `APPLICATION_NAME = "UCMeet.Chat"` |
| 15 | `GOOGLE_APP_ID_RELEASE = "1:326900467720:..."` | Firebase app ID from UCMeet project (TBD) |
| 16 | `GOOGLE_APP_ID_DEBUG = "1:326900467720:..."` | Firebase app ID from UCMeet project (TBD) |
| 17 | `GOOGLE_APP_ID_NIGHTLY = "1:326900467720:..."` | Same as release or remove |
| 19 | `METADATA_HOST_REVERSED = null` | `"org.ucmeet.UCMeetChat"` |
| 20 | `URL_WEBSITE = null` | `"https://www.ucmeet.info"` |
| 21 | `URL_LOGO = null` | `"https://www.ucmeet.info/logo.png"` (need actual URL) |
| 22 | `URL_COPYRIGHT = null` | `"https://www.ucmeet.info"` |
| 23 | `URL_ACCEPTABLE_USE = null` | `"https://www.ucmeet.info/terms"` |
| 24 | `URL_PRIVACY = null` | `"https://www.ucmeet.info/privacy"` |
| 25 | `URL_POLICY = null` | `"https://www.ucmeet.info/privacy"` |
| 26 | `SERVICES_MAPTILER_BASE_URL = null` | Keep null (uses default) or set if custom |
| 27 | `SERVICES_MAPTILER_APIKEY = null` | `"iKPA4bK9zgtadTEw8neu"` |
| 28-29 | `SERVICES_MAPTILER_LIGHT_MAPID = null` / `DARK` | Keep null (uses defaults) |
| 30 | `SERVICES_POSTHOG_HOST = null` | Keep null (already disabled) |
| 31 | `SERVICES_POSTHOG_APIKEY = null` | Keep null (already disabled) |
| 32 | `SERVICES_SENTRY_DSN = null` | Keep null (already disabled) |
| 33 | `SERVICES_SENTRY_DSN_RUST = null` | Keep null (already disabled) |
| 34 | `BUG_REPORT_URL = null` | Keep null (disables rageshake) |
| 35 | `BUG_REPORT_APP_NAME = null` | Keep null or set to `"ucmeet-android"` |

#### 1.3 `appconfig/src/main/kotlin/io/element/android/appconfig/ApplicationConfig.kt`

| Line | Current Value | Target Value |
|------|--------------|-------------|
| 20 | `APPLICATION_NAME = ""` | Keep `""` (read from resources, which we override) |
| 27 | `PRODUCTION_APPLICATION_NAME = "Element"` | `"UCMeet.Chat"` |
| 34 | `DESKTOP_APPLICATION_NAME = "Element"` | `"UCMeet.Chat"` |

#### 1.4 `appconfig/src/main/kotlin/io/element/android/appconfig/AuthenticationConfig.kt`

| Line | Current Value | Target Value |
|------|--------------|-------------|
| 12 | `MATRIX_ORG_URL = "https://matrix.org"` | `"https://matrix.ucmeet.org"` |

#### 1.5 `appconfig/src/main/kotlin/io/element/android/appconfig/PushConfig.kt`

| Line | Current Value | Target Value |
|------|--------------|-------------|
| 15 | `PUSHER_APP_ID = "de.spiritcroc.riotx"` | `"org.ucmeet.UCMeetChat.android"` |

#### 1.6 `appconfig/src/main/kotlin/io/element/android/appconfig/RageshakeConfig.kt`

| Line | Current Value | Target Value |
|------|--------------|-------------|
| 15 | `BUG_REPORT_URL = "https://rageshake.schildi.chat/api/submit"` | `""` (disabled) |
| 16 | `BUG_REPORT_APP_NAME = "schildichat-android-next"` | `"ucmeet-android"` |

#### 1.7 `appconfig/src/main/kotlin/io/element/android/appconfig/NotificationConfig.kt`

| Line | Current Value | Target Value |
|------|--------------|-------------|
| (accent) | `NOTIFICATION_ACCENT_COLOR = "#FF0A5C7C"` | `"#FF003B5D"` |

#### 1.8 `appconfig/src/main/kotlin/io/element/android/appconfig/MatrixConfiguration.kt`

| Line | Current Value | Target Value |
|------|--------------|-------------|
| (permalink) | `MATRIX_TO_PERMALINK_BASE_URL = "https://matrix.to/#/"` | Keep for now; change to `"https://ucmatrix.org/#/"` post-launch |
| (client permalink) | `clientPermalinkBaseUrl = null` | Keep null for now |

#### 1.9 `appconfig/src/main/kotlin/io/element/android/appconfig/LearnMoreConfig.kt`

| Line | Current Value | Target Value |
|------|--------------|-------------|
| 12 | `ENCRYPTION_URL = "https://element.io/help#encryption"` | `"https://www.ucmeet.info/support"` or keep Element's help (they explain Matrix encryption well) |
| 13 | `DEVICE_VERIFICATION_URL = "https://element.io/help#..."` | Same decision |
| 14 | `SECURE_BACKUP_URL = "https://element.io/help#..."` | Same decision |
| 15 | `IDENTITY_CHANGE_URL = "https://element.io/help#..."` | Same decision |
| 16 | `HISTORY_VISIBLE_URL = "https://element.io/en/help#..."` | Same decision |

**Decision Point:** Replace Element's help URLs with UCMeet ones (requires customer to create help content) or keep Element's URLs (they explain Matrix concepts accurately). Recommendation: keep Element URLs initially, replace when customer has their own help content.

#### 1.10 `settings.gradle.kts`

| Line | Current Value | Target Value |
|------|--------------|-------------|
| 56 | `rootProject.name = "SchildiNext"` | `rootProject.name = "UCMeetChat"` |

**Note:** Maven repos at `maven.spiritcroc.de` MUST be kept — they host the SC Rust SDK and wysiwyg binaries. Do not change these.

#### 1.11 `plugins/src/main/kotlin/Versions.kt`

| Field | Current Value | Target Value |
|-------|--------------|-------------|
| Keep as-is for SDK/build versions | COMPILE_SDK=36, TARGET_SDK=36, MIN_SDK_FOSS=24 | No change needed |

The actual app version is set in `app/build.gradle.kts` SC section, not here.

#### 1.12 `features/preferences/impl/.../about/ElementLegal.kt`

| Line | Current Value | Target Value |
|------|--------------|-------------|
| 22 | `COPYRIGHT_URL = "https://element.io/copyright"` | `"https://www.ucmeet.info"` |
| 23 | `USE_POLICY_URL = "https://element.io/acceptable-use-policy-terms"` | `"https://www.ucmeet.info/terms"` |
| 24 | `PRIVACY_URL = "https://schildi.chat/next/privacy/"` | `"https://www.ucmeet.info/privacy"` |

**Note:** Lines 18-21 have commented-out BuildConfig references. Consider uncommenting and using `BuildTimeConfig` values instead for DRYness. But this increases merge conflict risk with upstream.

#### 1.13 `libraries/matrix/api/build.gradle.kts`

| Line | Current Value | Target Value |
|------|--------------|-------------|
| 29 | `BuildTimeConfig.URL_WEBSITE ?: "https://schildi.chat"` | Fallback will be `"https://www.ucmeet.info"` (from BuildTimeConfig) |
| 33 | `BuildTimeConfig.URL_LOGO ?: "https://schildi.chat/img/icon-next.png"` | Fallback will use BuildTimeConfig value |
| 37 | `BuildTimeConfig.URL_ACCEPTABLE_USE ?: "https://schildi.chat/next/privacy//"` | Fallback will use BuildTimeConfig value |
| 41 | `BuildTimeConfig.URL_POLICY ?: "https://schildi.chat/next/privacy//"` | Fallback will use BuildTimeConfig value |

Since we're setting values in `BuildTimeConfig.kt`, these fallbacks won't be reached. But update them for safety.

---

## Phase 2: OIDC & Authentication (est. ~4h)

**Goal:** OIDC login works with `matrix.ucmeet.org`.

### File Changes

#### 2.1 `create_variant_resources.sh`

| Current | Target |
|---------|--------|
| `chat.schildi.android.$build_flavor.$build_type` | `org.ucmeet.UCMeetChat.$build_flavor.$build_type` (or simplify if removing beta/internal) |

After editing, re-run: `bash create_variant_resources.sh`

#### 2.2 Generated `variant.xml` files (6 files)

These will be regenerated by the script above. Verify:
- `app/src/fdroidScDefaultRelease/res/values/variant.xml` → `login_redirect_scheme = "org.ucmeet.UCMeetChat.default.release"`
- `app/src/fdroidScDefaultDebug/res/values/variant.xml` → `login_redirect_scheme = "org.ucmeet.UCMeetChat.default.debug"`
- (and 4 others if keeping beta/internal)

#### 2.3 `app/src/main/AndroidManifest.xml`

| Section | Current | Target |
|---------|---------|--------|
| Lines 80-87: OIDC callback | `@string/login_redirect_scheme` | No change needed (reads from variant.xml) |
| Lines 91-105: App links | Hosts: `app.element.io`, `develop.element.io`, `staging.element.io` | Remove or replace. If UCMeet has no web app, remove these intent-filters |
| Lines 110-120: Mobile links | Host: `mobile.element.io` | Remove |
| Deep link schemes | `elementx://`, `matrix://`, `element://` | Keep `matrix://`. Remove or rename `elementx://` and `element://` |

**Decision Point:** What deep link schemes should UCMeet.Chat support?
- `matrix://` — standard Matrix protocol, keep
- `elementx://open` — used for notification taps. Used internally, rename to `ucmeet://open` or keep
- `element://` — used for Element web links. Remove or replace

#### 2.4 `libraries/matrix/api/.../OidcConfig.kt`

| Field | Current | Target |
|-------|---------|--------|
| `CLIENT_URI` | from BuildConfig (set in 1.13) | Will be `"https://www.ucmeet.info"` |
| `LOGO_URI` | from BuildConfig | Will be customer's logo URL |
| `TOS_URI` | from BuildConfig | Will be `"https://www.ucmeet.info/terms"` |
| `POLICY_URI` | from BuildConfig | Will be `"https://www.ucmeet.info/privacy"` |
| `STATIC_REGISTRATIONS` | `"https://id.thirdroom.io/..." to "elementx"` | Clear this map (or add UCMeet MAS static registration if desired) |

#### 2.5 MAS Configuration (Server-Side)

Register the Android OIDC client with MAS on `ucmeet.org`:
- Redirect URI: `org.ucmeet.UCMeetChat.default.release:/` (for release builds)
- Client name: `UCMeet.Chat Android`

Or rely on Dynamic Client Registration (DCR), which worked on iOS.

---

## Phase 3: Push Notifications (est. ~12h)

**Goal:** Working push notifications via Sygnal.

### Push Strategy Decision

**Current SC setup:** UnifiedPush only (Firebase disabled). SC uses a FOSS FCM distributor that routes through `up.spiritcroc.de`.

**Options for UCMeet.Chat:**

| Option | Pros | Cons |
|--------|------|------|
| A: Firebase (FCM) via Sygnal | Standard Android push, most reliable | Requires Google Play Services, Firebase project setup |
| B: UnifiedPush via Sygnal | No Google dependency (good for Russian market) | Requires UnifiedPush distributor app on device (or embedded FOSS FCM) |
| C: Both (A + B) | Maximum compatibility | More testing, more config |
| D: Keep FOSS FCM distributor | Simplest change from SC baseline | Depends on spiritcroc.de infrastructure |

**Recommendation:** Option A (Firebase/FCM) for initial release — most reliable, standard Android experience. Add UnifiedPush later if needed for degoogled devices.

### File Changes

#### 3.1 `plugins/src/main/kotlin/ModulesConfig.kt`

| Line | Current | Target (Option A) | Target (Option C) |
|------|---------|-------------------|-------------------|
| 17 | `includeFirebase = false` | `includeFirebase = true` | `includeFirebase = true` |
| 18 | `includeUnifiedPush = true` | `includeUnifiedPush = false` | `includeUnifiedPush = true` |

#### 3.2 `libraries/pushproviders/firebase/.../FirebaseConfig.kt`

| Line | Current | Target |
|------|---------|--------|
| 16 | `PUSHER_HTTP_URL = "https://sygnal.schildi.chat/_matrix/push/v1/notify"` | `"https://push.ucmeet.org/_matrix/push/v1/notify"` |

#### 3.3 `libraries/pushproviders/unifiedpush/.../UnifiedPushConfig.kt`

| Line | Current | Target |
|------|---------|--------|
| 16 | `DEFAULT_PUSH_GATEWAY_HTTP_URL = "https://up.schildi.chat/_matrix/push/v1/notify"` | `"https://push.ucmeet.org/_matrix/push/v1/notify"` |

#### 3.4 `libraries/pushproviders/unifiedpush/.../FossFcmDistributor.kt`

| Field | Current | Target |
|-------|---------|--------|
| `vapid` | SC's VAPID key | **Decision Point:** Set up own WebPush endpoint, or disable FOSS FCM distributor entirely |
| `getEndpoint` | `https://up.spiritcroc.de/wpfcm?t=$token` | Own endpoint or disable |

**If using Firebase (Option A):** This file is not used (UnifiedPush disabled). No change needed.
**If using UnifiedPush:** Must set up own WebPush infrastructure or use a third-party provider.

#### 3.5 Firebase Configuration

**If using Firebase (Options A or C):**

Create `libraries/pushproviders/firebase/src/sc/res/values/firebase.xml` with UCMeet values:

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="default_web_client_id" translatable="false">FROM_GOOGLE_SERVICES_JSON</string>
    <string name="firebase_database_url" translatable="false">FROM_GOOGLE_SERVICES_JSON</string>
    <string name="gcm_defaultSenderId" translatable="false">FROM_GOOGLE_SERVICES_JSON</string>
    <string name="google_api_key" translatable="false">FROM_GOOGLE_SERVICES_JSON</string>
    <string name="google_app_id" translatable="false">FROM_GOOGLE_SERVICES_JSON</string>
    <string name="google_crash_reporting_api_key" translatable="false">FROM_GOOGLE_SERVICES_JSON</string>
    <string name="google_storage_bucket" translatable="false">FROM_GOOGLE_SERVICES_JSON</string>
    <string name="project_id" translatable="false">FROM_GOOGLE_SERVICES_JSON</string>
</resources>
```

Values come from the UCMeet Firebase project's `google-services.json`. The migration guide mentions reusing the iOS Firebase project (`matrix-8c24a`) — check if this project already has an Android app registered.

Also update `BuildTimeConfig.kt` `GOOGLE_APP_ID_*` values (Phase 1.2).

#### 3.6 Sygnal Configuration (Server-Side, Customer Action)

```yaml
# Add to sygnal.yaml on push.ucmeet.org
apps:
  org.ucmeet.UCMeetChat.android:
    type: gcm
    api_version: v1
    project_id: <firebase-project-id>
    service_account_file: /path/to/service-account.json
```

The `app_id` must match `PushConfig.PUSHER_APP_ID` exactly: `org.ucmeet.UCMeetChat.android`

---

## Phase 4: Branding & Visual Identity (est. ~15h)

**Goal:** Full visual rebrand with navy blue #003B5D theme.

### 4.1 App Icons

Replace icons in these directories:

| Directory | Files | Sizes |
|-----------|-------|-------|
| `app/src/sc/res/mipmap-mdpi/` | `ic_launcher.png`, `ic_launcher_monochrome.png` | 48x48 |
| `app/src/sc/res/mipmap-hdpi/` | Same | 72x72 |
| `app/src/sc/res/mipmap-xhdpi/` | Same | 96x96 |
| `app/src/sc/res/mipmap-xxhdpi/` | Same | 144x144 |
| `app/src/sc/res/mipmap-xxxhdpi/` | Same | 192x192 |
| `app/src/fdroidScDefaultRelease/res/mipmap-*/` | `ic_launcher_foreground.png` | All densities |
| `app/src/fdroidScDefaultRelease/res/drawable/` | `ic_launcher_background.xml` | Vector |
| `app/src/fdroidScDefaultDebug/res/mipmap-*/` | Same (debug variant) | All densities |

**Also needed:**
- Play Store icon: 512x512 PNG
- Adaptive icon foreground/background layers
- Monochrome icon for Android 13+ themed icons

**Decision Point:** Customer must provide UCMeet.Chat icon assets. Same icon as iOS or different?

### 4.2 SC Logo Assets

Replace in `schildi/lib/src/main/res/`:

| File | Current | Target |
|------|---------|--------|
| `drawable-mdpi/sc_logo_atom.png` | SC turtle logo | UCMeet.Chat logo |
| `drawable-hdpi/sc_logo_atom.png` | Same | Same |
| `drawable-xhdpi/sc_logo_atom.png` | Same | Same |
| `drawable-xxhdpi/sc_logo_atom.png` | Same | Same |
| `drawable-xxxhdpi/sc_logo_atom.png` | Same | Same |

### 4.3 Notification Icon

| File | Current | Target |
|------|---------|--------|
| `schildi/lib/src/main/res/drawable/ic_notification_sc.xml` | SC turtle vector (black) | UCMeet.Chat silhouette (must be single-color for notification tray) |

### 4.4 Color Theme — Navy Blue

#### `schildi/theme/src/main/kotlin/chat/schildi/theme/ScColors.kt`

Current accent colors (SC green palette) need to be replaced with navy blue:

| Color Constant | Current (approx) | Target |
|---------------|-------------------|--------|
| Primary accent | Green (#8bc34a area) | `#003B5D` (navy900) |
| Accent hover | Green variant | `#004A75` (navy800) |
| Accent pressed | Green variant | `#005A8E` (navy700) |
| Dark accent | N/A | `#002D47` (navy1000) |
| Darkest accent | N/A | `#001F31` (navy1100) |

Onboarding gradient colors should also change to navy blue palette.

#### `schildi/theme/src/main/kotlin/chat/schildi/theme/ScLight.kt`

Map all accent/brand color tokens to navy blue variants. This includes:
- Material color scheme overrides (primary, secondary, tertiary)
- SemanticColors (text, icon, border, badge, gradient tokens)
- Bubble colors

#### `schildi/theme/src/main/kotlin/chat/schildi/theme/ScDark.kt`

Same as ScLight but adapted for dark backgrounds. Navy blue needs lighter tints for dark mode readability.

#### `schildi/theme/src/main/kotlin/chat/schildi/theme/ScBlack.kt`

Minimal changes — inherits from dark theme. Verify navy accents are visible on pure black.

#### `schildi/theme/src/main/kotlin/chat/schildi/theme/ScThemeExposures.kt`

Update any SC-specific color exposures (bubble colors, badge colors, etc.)

### 4.5 Token Override Mapping (iOS → Android)

The iOS fork overrides 47 Compound tokens. Map these to Android equivalents:

| iOS Token Category | Android Location | Count |
|-------------------|------------------|-------|
| Accent backgrounds (rest/hover/press/select) | `ScLight.kt`, `ScDark.kt` SemanticColors | ~8 |
| Icon colors (accent primary/tertiary) | SemanticColors `iconAccentPrimary`, etc. | ~4 |
| Text colors (action accent, badge) | SemanticColors text section | ~4 |
| Border colors (accent subtle) | SemanticColors border section | ~2 |
| Badge backgrounds | SemanticColors badge section | ~4 |
| Success tokens (green → navy) | SemanticColors (if overriding) | ~6 |
| Send button gradient | SemanticColors gradient section | 4 stops |
| Home screen gradient | SemanticColors gradient section | 5 stops |

**Note:** Android SC theme structure differs from iOS Compound. Review each file holistically rather than doing 1:1 token mapping.

---

## Phase 5: Localization (est. ~6h)

**Goal:** en + ru fully working, unused locales removed.

### File Changes

#### 5.1 `plugins/src/main/kotlin/extension/locales.kt`

| Current | Target |
|---------|--------|
| 35+ locales (autogenerated) | `"en", "ru"` (and optionally `"en-rUS"`) |

**Note:** File header says "generated by importSupportedLocalesFromLocalazy.py, do not edit" — we edit anyway since we're forking, not using Localazy.

#### 5.2 SC-Specific Strings

| File | Action |
|------|--------|
| `schildi/lib/src/main/res/values/strings.xml` | Replace "SchildiChat" → "UCMeet.Chat", "turtle" → neutral, review all 150+ strings |
| `schildi/lib/src/main/res/values-ru/strings.xml` | Same replacements in Russian |

Key strings to change:
- `sc_onboarding_welcome_title`: "Welcome to SchildiChat" → "Welcome to UCMeet.Chat"
- `sc_onboarding_welcome_summary`: "Bringing turtles into the Matrix" → Customer-provided tagline
- `sc_pref_tweaks_title`: "Turtle tweaks" → "Settings" or similar neutral term

#### 5.3 Other Locale String Directories

Delete or ignore string files for locales we're not supporting:
- `schildi/lib/src/main/res/values-ar/`, `values-cs/`, `values-de/`, etc.
- Keep only `values/` (English) and `values-ru/` (Russian)

#### 5.4 Metadata Files

| File | Current | Target |
|------|---------|--------|
| `metadata/en-US/title.txt` | "SchildiChat Next" | "UCMeet.Chat" |
| `metadata/en-US/short_description.txt` | "Next-generation SchildiChat..." | Customer-provided |
| `metadata/en-US/full_description.txt` | SchildiChat description | Customer-provided |

Create `metadata/ru/` with Russian translations.

---

## Phase 6: Calls Configuration (est. ~4h)

**Goal:** Working voice/video calls via `call.ucmeet.org`.

### File Changes

#### 6.1 `features/call/impl/src/main/AndroidManifest.xml`

| Section | Current | Target |
|---------|---------|--------|
| Lines 39-49: App link | `android:host="call.element.io"` | `android:host="call.ucmeet.org"` |
| Lines 51-59: Custom scheme | `android:scheme="element"`, `android:host="call"` | `android:scheme="org.ucmeet.call"` (no host, use path) or keep `element://call` scheme |
| Lines 61-68: Custom scheme | `android:scheme="io.element.call"` | `android:scheme="org.ucmeet.call"` |
| Line 37 | `android:taskAffinity="io.element.android.features.call"` | Change to `"org.ucmeet.UCMeetChat.features.call"` |

#### 6.2 `features/call/impl/.../CallIntentDataParser.kt`

| Line | Current | Target |
|------|---------|--------|
| 18-20 | `knownHosts = sequenceOf("call.element.io")` | `knownHosts = sequenceOf("call.ucmeet.org")` |
| 27 | `scheme == "element" && parsedUrl.host == "call"` | Update scheme check if changed |
| 30 | `scheme == "io.element.call"` | Update to `"org.ucmeet.call"` |

#### 6.3 Element Call Analytics

Already disabled via `BuildTimeConfig.kt` null values (Phase 1.2).

#### 6.4 Server-Side: assetlinks.json

Customer must host `https://call.ucmeet.org/.well-known/assetlinks.json` with the app's signing certificate fingerprint for verified app links.

---

## Phase 7: Analytics Removal & Security Audit (est. ~4h)

**Goal:** Zero telemetry, clean security posture.

### Verification (Most Already Disabled in SC)

| Service | Config File | Current SC State | Action |
|---------|------------|------------------|--------|
| PostHog | `BuildTimeConfig.kt` | `null` (disabled) | Verify, keep null |
| Sentry | `BuildTimeConfig.kt` | `null` (disabled) | Verify, keep null |
| Sentry Rust | `BuildTimeConfig.kt` | `null` (disabled) | Verify, keep null |
| Rageshake | `RageshakeConfig.kt` | SC's rageshake URL | Set to `""` (Phase 1.6) |
| Analytics module | `ModulesConfig.kt` | `AnalyticsConfig.Disabled` (hardcoded) | Verify, keep |
| Element Call PostHog | Via BuildTimeConfig | `null` | Verify |
| Element Call Sentry | Via BuildTimeConfig | `null` | Verify |

### Additional Security Audit

| Check | Files to Inspect | Action |
|-------|-----------------|--------|
| Hardcoded API keys | Grep for API keys, tokens | Remove/replace SC keys |
| Firebase credentials | `firebase.xml` files | Replace with UCMeet values |
| VAPID key in FossFcmDistributor | `FossFcmDistributor.kt` | Replace or disable |
| Debug keystore credentials | `app/build.gradle.kts` signing configs | Verify debug-only |
| Network endpoints | All `Config.kt` files | Verify all point to UCMeet infra |

### MapTiler Configuration

| File | Field | Target |
|------|-------|--------|
| `BuildTimeConfig.kt` | `SERVICES_MAPTILER_APIKEY` | `"iKPA4bK9zgtadTEw8neu"` |

---

## Phase 8: Release Build & Signing (est. ~10h)

**Goal:** Signed release AAB ready for Play Store.

### Tasks

| # | Task | Details |
|---|------|---------|
| 8.1 | Generate release keystore | `keytool -genkey -v -keystore ucmeet-release.keystore -alias ucmeet -keyalg RSA -keysize 2048 -validity 10000` |
| 8.2 | Configure signing in `app/build.gradle.kts` | Add `signingConfigs { create("release") { ... } }` |
| 8.3 | Build release AAB | `./gradlew bundleFdroidScDefaultRelease` |
| 8.4 | Verify R8/ProGuard | Ensure minification doesn't break Matrix SDK FFI |
| 8.5 | Full E2E test on physical device | Login, messages, push, calls, encryption |
| 8.6 | Performance test | Startup time, memory usage |
| 8.7 | Version and metadata | Final version 1.0.0 (1) |

**Decision Point:** Use Play App Signing (Google manages key) or self-managed signing? Recommendation: Play App Signing for security and key recovery.

---

## Phase 9: Google Play Publication (est. ~8h)

**Goal:** App published on Google Play.

### Tasks

| # | Task | Details |
|---|------|---------|
| 9.1 | Create Play Console listing | Title: "UCMeet.Chat", descriptions in EN + RU |
| 9.2 | Upload AAB to internal testing | Verify on multiple devices |
| 9.3 | Screenshots | Phone screenshots in EN + RU |
| 9.4 | Content rating (IARC) | Messaging app, E2EE |
| 9.5 | Data safety section | Declare: E2EE, no analytics, location (optional) |
| 9.6 | Privacy policy link | `https://www.ucmeet.info/privacy` |
| 9.7 | Promote to production | After internal testing passes |

---

## Decision Points Summary

| # | Decision | Options | Recommendation | Blocking? |
|---|----------|---------|---------------|-----------|
| D1 | Push strategy | FCM / UnifiedPush / Both | FCM for initial release | Yes (Phase 3) |
| D2 | Keep SC variants? | Keep all 3 / Keep default only | Keep default only | No |
| D3 | LearnMoreConfig URLs | Replace with UCMeet / Keep Element | Keep Element initially | No |
| D4 | Deep link schemes | Rename to ucmeet:// / Keep element:// internally | Rename for clean branding | No |
| D5 | Firebase project | Reuse iOS project / Create new | Create new Android app in existing project | Yes (Phase 3) |
| D6 | FOSS FCM distributor | Set up own / Disable / Keep SC's | Disable (use native FCM) | No |
| D7 | Icon assets | Customer provides / Developer creates | Customer provides | Yes (Phase 4) |
| D8 | Onboarding tagline | Customer provides / Developer writes | Customer provides | No |
| D9 | Full git history | Fetch unshallow / Keep shallow | Fetch unshallow for merge tooling | No |
| D10 | `chat.schildi.*` package names | Rename to `org.ucmeet.*` / Keep for merge compatibility | **Keep** — renaming 172+ files breaks all future upstream merges | No |
| D11 | Play App Signing | Google-managed / Self-managed | Google-managed | No |
| D12 | Permalink base URL | Change now / Post-launch | Post-launch (ucmatrix.org) | No |

---

## Minimal Change Strategy

To ease future upstream merges (per migration guide advice), prioritize:

1. **Change config files only** — `BuildTimeConfig.kt`, `appconfig/*.kt`, `build.gradle.kts`
2. **Do NOT rename `chat.schildi.*` Kotlin packages** — these 172+ files would cause massive merge conflicts. The package names are internal and invisible to users.
3. **Do NOT rename `io.element.*` packages** — same reason.
4. **Override via resource/flavor system** where possible instead of editing source files.
5. **Keep SC merge scripts** (`pre_merge.sh`, `fix_merge.sh`) functional.
6. **Minimize changes to upstream code** (files outside `schildi/`, `appconfig/`, `plugins/`, `app/build.gradle.kts`).

### Files That MUST Change (Minimal Set)

| Category | Files | Count |
|----------|-------|-------|
| Build config | `app/build.gradle.kts`, `BuildTimeConfig.kt`, `ModulesConfig.kt`, `Versions.kt` (if version change) | 4 |
| App config | `ApplicationConfig.kt`, `AuthenticationConfig.kt`, `PushConfig.kt`, `RageshakeConfig.kt`, `NotificationConfig.kt`, `MatrixConfiguration.kt`, `LearnMoreConfig.kt` | 7 |
| OIDC | `create_variant_resources.sh` + regenerated `variant.xml` files, `OidcConfig.kt` | 8 |
| Push | `FirebaseConfig.kt`, `UnifiedPushConfig.kt`, `firebase.xml` | 3 |
| Calls | `features/call/impl/AndroidManifest.xml`, `CallIntentDataParser.kt` | 2 |
| Legal | `ElementLegal.kt` | 1 |
| Theme | `ScColors.kt`, `ScLight.kt`, `ScDark.kt`, `ScBlack.kt`, `ScThemeExposures.kt` | 5 |
| Strings | `schildi/lib/.../values/strings.xml`, `values-ru/strings.xml` | 2 |
| Locales | `locales.kt` | 1 |
| Settings | `settings.gradle.kts` | 1 |
| Manifest | `app/src/main/AndroidManifest.xml` | 1 |
| Icons | `app/src/sc/res/mipmap-*/` (10 files), `sc_logo_atom` (5 files), notification icon (1) | 16 |
| Metadata | `metadata/en-US/*.txt` | 3 |
| **Total** | | **~54 files** |

---

## Estimated Total Effort

| Phase | Hours |
|-------|-------|
| 0. Environment Setup | 4h |
| 1. Identity & Application ID | 12h |
| 2. OIDC & Authentication | 4h |
| 3. Push Notifications | 12h |
| 4. Branding & Visual Identity | 15h |
| 5. Localization | 6h |
| 6. Calls Configuration | 4h |
| 7. Analytics & Security Audit | 4h |
| 8. Release Build & Signing | 10h |
| 9. Google Play Publication | 8h |
| **Total** | **~79h** |
| **Buffer (20%)** | **~16h** |
| **Grand Total** | **~95h** |

The estimate is lower than the migration guide's 114h because:
- SC already has analytics disabled (saves ~2h)
- SC already has Russian translations (saves ~3h)
- SC theme system is well-structured for color swaps (saves ~5h)
- We're keeping `chat.schildi.*` package names (saves ~10h of renaming + testing)
