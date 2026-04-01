# UCMeet.Chat Android — Implementation Progress

**Last updated:** 2026-04-01
**Branch:** `ucmeet` (7 commits ahead of `upstream/main`)
**Build status:** GREEN ✓

---

## Git History (our commits)

```
f0525e6  Phase 4: Color theme — navy blue #003B5D replaces SC green accent
be136ea  Phase 7: Analytics audit — fix remaining SC endpoints, placeholder WebPush config
b4da86a  Phase 5: Localization — trim to en+ru, rebrand onboarding strings
4593f9b  docs: update progress with priority recommendations
278a603  docs: add implementation progress tracker
b14d5d8  Phase 2: OIDC, deep links, and call configuration for UCMeet
75a2829  Phase 1: Rebrand identity and configuration to UCMeet.Chat
5068492  Add migration guide and implementation plan for UCMeet.Chat fork
```

---

## Phase Status

| Phase | Description | Status | Commits |
|-------|-------------|--------|---------|
| 0 | Environment setup, first build | ✅ Done | — |
| 1 | Identity & configuration | ✅ Done | `75a2829` |
| 2 | OIDC, deep links, calls | ✅ Done | `b14d5d8` |
| 3 | Push notifications (Firebase) | ⏳ Blocked — needs Firebase credentials |
| 4 | Branding & colors (navy blue) | ✅ Done | `f0525e6` |
| 5 | Localization (en + ru) | ✅ Done | `b4da86a` |
| 6 | Calls configuration | ✅ Done (merged into Phase 2) | `b14d5d8` |
| 7 | Analytics removal & endpoint audit | ✅ Done | `be136ea` |
| 8 | Release build & signing | ⏳ Blocked — needs keystore |
| 9 | Google Play publication | ⏳ Blocked — needs Play Console |

---

## What Was Done

### Phase 1 — Identity & Configuration (12 files)

| File | Change |
|------|--------|
| `plugins/BuildTimeConfig.kt` | APPLICATION_NAME="UCMeet.Chat", METADATA_HOST_REVERSED="org.ucmeet.UCMeetChat", all URLs, MapTiler key |
| `app/build.gradle.kts` | applicationId=`org.ucmeet.UCMeetChat`, version 1.0.0, app names |
| `appconfig/ApplicationConfig.kt` | PRODUCTION/DESKTOP_APPLICATION_NAME="UCMeet.Chat" |
| `appconfig/AuthenticationConfig.kt` | Default homeserver → `matrix.ucmeet.org` |
| `appconfig/PushConfig.kt` | PUSHER_APP_ID="org.ucmeet.UCMeetChat.android" |
| `appconfig/RageshakeConfig.kt` | BUG_REPORT_URL="" (disabled), app name="ucmeet-android" |
| `appconfig/NotificationConfig.kt` | Accent color → `#FF003B5D` (navy) |
| `preferences/.../ElementLegal.kt` | Copyright/ToS/Privacy → ucmeet.info |
| `libraries/matrix/api/build.gradle.kts` | OIDC fallback URLs → ucmeet.info |
| `settings.gradle.kts` | rootProject.name="UCMeetChat" |
| `pushproviders/firebase/FirebaseConfig.kt` | PUSHER_HTTP_URL → `https://push.ucmeet.org/...` |
| `pushproviders/unifiedpush/UnifiedPushConfig.kt` | DEFAULT_PUSH_GATEWAY_HTTP_URL → `https://push.ucmeet.org/...` |

### Phase 2 — OIDC, Deep Links, Calls (13 files)

| File | Change |
|------|--------|
| `create_variant_resources.sh` | Scheme prefix → `org.ucmeet.UCMeetChat` |
| 6× `variant.xml` | login_redirect_scheme → `org.ucmeet.UCMeetChat.{variant}.{type}` |
| `app/src/main/AndroidManifest.xml` | `elementx://` → `ucmeet://`, removed Element web app links |
| `PlatformInitializer.kt` | ELEMENT_X_TARGET → "ucmeet" (log/trace target) |
| `deeplink/impl/Constants.kt` | SCHEME → "ucmeet" |
| `features/call/impl/AndroidManifest.xml` | `call.element.io` → `call.ucmeet.org`, `io.element.call` → `org.ucmeet.call` |
| `CallIntentDataParser.kt` | knownHosts → "call.ucmeet.org", schemes updated |
| `OidcConfig.kt` | Cleared static registrations map (using DCR) |

### Phase 5 — Localization (17 files)

| File | Change |
|------|--------|
| `plugins/.../locales.kt` | Trimmed to `en`, `en-rUS`, `ru` only |
| 14× deleted locale dirs | Removed values-ar/be/cs/de/eo/es/fr/in/ja/lv/pt-rBR/sk/uk/zh-rCN |
| `schildi/lib/.../values/strings.xml` | `sc_onboarding_welcome_title` → "Welcome to UCMeet.Chat"; `sc_pref_tweaks_title` → "Tweaks" |
| `schildi/lib/.../values-ru/strings.xml` | `sc_onboarding_welcome_title` → "Добро пожаловать в UCMeet.Chat" |

Note: Onboarding tagline ("Bringing turtles into the Matrix") left as-is per customer decision.

### Phase 7 — Analytics Audit & Endpoint Cleanup (2 files)

| File | Change |
|------|--------|
| `features/preferences/impl/build.gradle.kts` | URL_PRIVACY fallback → `https://www.ucmeet.info/privacy` |
| `FossFcmDistributor.kt` | SC WebPush endpoint + VAPID replaced with UCMeet placeholders (TODO: set up push.ucmeet.org) |

Notes:
- `ModulesConfig.kt` already hardcodes `AnalyticsConfig.Disabled` — no change needed
- `SERVICES_POSTHOG_HOST` and `SERVICES_SENTRY_DSN` already null in BuildTimeConfig — clean
- `BUG_REPORT_URL` already empty string — crash reporting disabled
- `maven.spiritcroc.de` intentionally kept — required for SC's Rust Matrix SDK

### Phase 4 — Color Theme: Navy Blue (1 file)

| File | Change |
|------|--------|
| `schildi/theme/src/main/kotlin/chat/schildi/theme/ScColors.kt` | `colorAccentGreen` → `#003B5D`; alpha variants (_21/_30/_80) updated; onboarding gradient light → pale navy `#E6EEF4`; gradient dark + icon bg top stop → `#003B5D` |

Note: ScLight.kt, ScDark.kt, ScBlack.kt, ScThemeExposures.kt all reference `ScColors` constants and updated automatically — no direct edits needed.

---

## Remaining Work (Blocked on Customer)

### Phase 3 — Push Notifications (~12h when unblocked)

**Need from customer:**
- `google-services.json` from new Firebase project → extract values into `firebase.xml`
- Sygnal server configured on `push.ucmeet.org`:
  ```yaml
  org.ucmeet.UCMeetChat.android:
    type: gcm
    api_version: v1
    project_id: <firebase-project-id>
    service_account_file: /path/to/service-account.json
  ```
- Decision on UnifiedPush embedded FCM relay (currently placeholder TODO in FossFcmDistributor)

### App Icons (~2h when assets provided)

Customer confirmed: same icons as iOS fork.

Needed densities:
- mdpi (48×48), hdpi (72×72), xhdpi (96×96), xxhdpi (144×144), xxxhdpi (192×192)
- Adaptive icon: foreground layer + background layer
- Play Store feature graphic: 512×512

### Phase 8 — Release Build & Signing

Needs signing keystore. Once available:
- Add `keystore.jks` + `keystore.properties`
- Update `app/build.gradle.kts` signingConfigs

### Phase 9 — Google Play Publication

Needs Play Console access. APK/AAB targets: `gplayScDefaultRelease`.

---

## Open Decisions

| # | Decision | Status |
|---|----------|--------|
| D1 | Push: both FCM + UnifiedPush | ✅ Confirmed (both enabled) |
| D5 | Firebase project | ⏳ Customer creating new project |
| D7 | Icon assets | ⏳ Customer to provide (same as iOS) |
| D8 | Onboarding tagline | ✅ Leave as-is ("Bringing turtles into the Matrix") |
| D12 | Permalink base URL (ucmatrix.org) | Post-launch |

---

## Build Info

```
Variant:    fdroidScDefaultDebug
Package:    org.ucmeet.UCMeetChat.debug
App name:   UCMeet.Chat
Version:    1.0.0-ex_26_3_3 (code: 1)
Min SDK:    24 (Android 7.0)
Target SDK: 36 (Android 16)
Build time: ~1-2 min (incremental), ~5 min (clean)
```

Build command:
```bash
./gradlew assembleFdroidScDefaultDebug --no-daemon
```

---

## Customer Infrastructure (for reference)

| Service | URL |
|---------|-----|
| Homeserver | `matrix.ucmeet.org` |
| Push gateway | `https://push.ucmeet.org` |
| Element Call | `call.ucmeet.org` |
| OIDC (MAS) | on `ucmeet.org` |
| Website / Privacy / ToS | `https://www.ucmeet.info` |

---

## File Count Summary

| Phase | Files Changed |
|-------|--------------|
| 1 | 12 |
| 2 | 13 |
| 5 | 17 (14 deletions + 3 edits) |
| 7 | 2 |
| 4 | 1 |
| **Total** | **45** |
