# UCMeet.Chat Android — Implementation Progress

**Last updated:** 2026-03-31
**Branch:** `ucmeet` (4 commits ahead of `upstream/main`)
**Build status:** GREEN ✓

---

## Git History (our commits)

```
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

## Priority Recommendations

### ★★★ Do Now (no blockers, can be done in parallel)

| Priority | Phase | Task | Est. |
|----------|-------|------|------|
| 1 | 5 | **Localization** — trim locales to en+ru, replace "SchildiChat" strings | ~4h |
| 2 | 7 | **Analytics audit** — verify SC's disabled state, check for leaked endpoints | ~2h |
| 3 | 4 | **Color theme** — navy blue `#003B5D` across all theme files | ~10h |

### ★★ Do Next (needs customer input first)

| Priority | Phase | Task | Blocked On |
|----------|-------|------|-----------|
| 4 | 3 | **Push notifications** — Firebase + Sygnal config | Customer: Firebase project credentials |
| 5 | 4 | **App icons** — replace SC turtle icons | Customer: UCMeet.Chat icon assets |

### ★ Do Last

| Priority | Phase | Task | Blocked On |
|----------|-------|------|-----------|
| 6 | 8 | **Release build & signing** | Signing keystore |
| 7 | 9 | **Google Play publication** | Play Console access + all above done |

---

## What's Next — Detail

### Next: Phase 5 — Localization (~4h)
**Files:** `plugins/.../locales.kt`, `schildi/lib/.../values/strings.xml`, `values-ru/strings.xml`

- Trim locale list from 35 → `en` + `ru`
- Replace "SchildiChat" → "UCMeet.Chat" in SC-specific strings
- Replace turtle-themed strings (onboarding, preferences)
- Keep Russian translations — SC already has full `values-ru` coverage

### Then: Phase 7 — Analytics Audit (~2h)
- Confirm `ModulesConfig.kt` has `AnalyticsConfig.Disabled` (hardcoded `if (true)`)
- Grep for any SC/sygnal/element analytics endpoints still present
- Confirm MapTiler key `iKPA4bK9zgtadTEw8neu` flows correctly
- Check `FossFcmDistributor.kt` VAPID key (SC infra) — disable if not using UnifiedPush

### Then: Phase 4 — Colors (~10h)
**Files:** `schildi/theme/ScColors.kt`, `ScLight.kt`, `ScDark.kt`, `ScBlack.kt`, `ScThemeExposures.kt`

Replace SC's green/teal accent palette with:
- `#003B5D` — primary (navy900)
- `#004A75` — hovered (navy800)
- `#005A8E` — pressed (navy700)
- `#002D47` — dark (navy1000)
- `#001F31` — darkest (navy1100)

### Pending Customer: Phase 3 — Push (~12h when unblocked)
**Need from customer:**
- Decision: FCM / UnifiedPush / both (FCM recommended)
- Firebase project credentials (`google-services.json` values for `firebase.xml`)
- Sygnal configured on `push.ucmeet.org`:
  ```yaml
  org.ucmeet.UCMeetChat.android:
    type: gcm
    api_version: v1
    project_id: <firebase-project-id>
    service_account_file: /path/to/service-account.json
  ```

### Pending Customer: Icons
Needed densities: mdpi(48), hdpi(72), xhdpi(96), xxhdpi(144), xxxhdpi(192) + adaptive foreground/background layers + Play Store 512×512.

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
