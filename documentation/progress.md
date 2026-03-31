# UCMeet.Chat Android — Implementation Progress

**Last updated:** 2026-03-31
**Branch:** `ucmeet` (3 commits ahead of `upstream/main`)
**Build status:** GREEN ✓

---

## Git History (our commits)

```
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
| 4 | Branding & colors (navy blue) | 🔜 Ready | — |
| 5 | Localization (en + ru) | 🔜 Ready | — |
| 6 | Calls configuration | ✅ Done (merged into Phase 2) | `b14d5d8` |
| 7 | Analytics removal & security audit | 🔜 Ready (mostly already clean) | — |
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

---

## What's Next (Recommended Order)

### 1. Phase 4 — Colors (Ready Now, ~10h)
**Files:** `schildi/theme/ScColors.kt`, `ScLight.kt`, `ScDark.kt`, `ScBlack.kt`, `ScThemeExposures.kt`

Replace SC's green accent palette with UCMeet navy blue:
- `#003B5D` — primary (navy900)
- `#004A75` — hovered (navy800)
- `#005A8E` — pressed (navy700)
- `#002D47` — dark (navy1000)
- `#001F31` — darkest (navy1100)

No blockers. Only customer icon assets are still missing (separate from colors).

### 2. Phase 5 — Localization (Ready Now, ~4h)
**Files:** `plugins/.../locales.kt`, `schildi/lib/.../values/strings.xml`, `values-ru/strings.xml`

- Trim locale list to `en` + `ru`
- Replace "SchildiChat" → "UCMeet.Chat" in SC-specific strings (~150 strings)
- Replace "turtle" references in onboarding/preference strings

No blockers.

### 3. Phase 7 — Analytics Audit (Ready Now, ~2h)
Quick verification pass — SC already disables most analytics. Check:
- Verify ModulesConfig has `AnalyticsConfig.Disabled`
- Grep for any remaining SC/sygnal endpoints
- Verify MapTiler key flows through correctly

### 4. Phase 3 — Push Notifications (Blocked)
**Needs from customer:**
- Firebase project credentials (`google-services.json` or equivalent `firebase.xml` values)
- Sygnal configured on `push.ucmeet.org` with `type: gcm` and app ID `org.ucmeet.UCMeetChat.android`

Decision still open: FCM only, UnifiedPush only, or both. FCM recommended for initial release.

### 5. Phase 4 (icons) — Blocked
**Needs from customer:** UCMeet.Chat icon assets in all Android densities (mdpi/hdpi/xhdpi/xxhdpi/xxxhdpi + adaptive icon layers).

---

## Open Decisions

| # | Decision | Status |
|---|----------|--------|
| D1 | Push: FCM vs UnifiedPush | ⏳ Pending customer input |
| D5 | Firebase project (reuse iOS `matrix-8c24a` or new) | ⏳ Pending customer |
| D7 | Icon assets | ⏳ Customer to provide |
| D8 | Onboarding tagline (replaces "Bringing turtles into the Matrix") | ⏳ Customer to provide |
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
| Remaining (est.) | ~29 |
| **Total (est.)** | **~54** |
