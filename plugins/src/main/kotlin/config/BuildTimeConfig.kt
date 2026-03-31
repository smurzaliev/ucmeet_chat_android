/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package config

object BuildTimeConfig {
    //const val APPLICATION_ID = "io.element.android.x"
    const val APPLICATION_NAME = "UCMeet.Chat"
    // UCMeet: Google App IDs — TBD from Firebase project google-services.json
    const val GOOGLE_APP_ID_RELEASE = "1:326900467720:android:675ae0d20ab67aa73b29bd"
    const val GOOGLE_APP_ID_DEBUG = "1:326900467720:android:675ae0d20ab67aa73b29bd"
    const val GOOGLE_APP_ID_NIGHTLY = "1:326900467720:android:675ae0d20ab67aa73b29bd"

    val METADATA_HOST_REVERSED: String? = "org.ucmeet.UCMeetChat"
    val URL_WEBSITE: String? = "https://www.ucmeet.info"
    val URL_LOGO: String? = "https://www.ucmeet.info/logo.png"
    val URL_COPYRIGHT: String? = "https://www.ucmeet.info"
    val URL_ACCEPTABLE_USE: String? = "https://www.ucmeet.info/terms"
    val URL_PRIVACY: String? = "https://www.ucmeet.info/privacy"
    val URL_POLICY: String? = "https://www.ucmeet.info/privacy"
    val SERVICES_MAPTILER_BASE_URL: String? = null
    val SERVICES_MAPTILER_APIKEY: String? = "iKPA4bK9zgtadTEw8neu"
    val SERVICES_MAPTILER_LIGHT_MAPID: String? = null
    val SERVICES_MAPTILER_DARK_MAPID: String? = null
    val SERVICES_POSTHOG_HOST: String? = null
    val SERVICES_POSTHOG_APIKEY: String? = null
    val SERVICES_SENTRY_DSN: String? = null
    val SERVICES_SENTRY_DSN_RUST: String? = null
    val BUG_REPORT_URL: String? = null
    val BUG_REPORT_APP_NAME: String? = null

    const val PUSH_CONFIG_INCLUDE_FIREBASE = true
    const val PUSH_CONFIG_INCLUDE_UNIFIED_PUSH = true
}
