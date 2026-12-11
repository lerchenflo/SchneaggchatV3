package org.lerchenflo.schneaggchatv3mp.chat.domain

import kotlin.time.Duration.Companion.days

/**
 * Images and voice messages this young download by themselves (sync, missing-media check); older
 * ones only when the user taps them, so a login or reinstall does not pull 60 days of media at
 * once (user, 2026-11-29).
 */
val MEDIA_AUTO_DOWNLOAD_WINDOW = 7.days

/** Whether the media of a message sent at [sendDateMillis] downloads by itself. */
fun isInMediaAutoDownloadWindow(sendDateMillis: Long, nowMillis: Long): Boolean =
    nowMillis - sendDateMillis <= MEDIA_AUTO_DOWNLOAD_WINDOW.inWholeMilliseconds

/**
 * Whether an image message has a picture to show: its file is on this device, or it can still be
 * loaded (on the server, not deleted there). Deleted on the server and not here: it never comes.
 */
fun Message.isViewableImage(): Boolean =
    !pictureUrl.isNullOrEmpty() || (id != null && !mediaExpired)
