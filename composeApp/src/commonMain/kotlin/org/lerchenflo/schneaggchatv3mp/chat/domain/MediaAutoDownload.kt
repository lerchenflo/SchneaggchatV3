package org.lerchenflo.schneaggchatv3mp.chat.domain

import kotlin.time.Duration.Companion.days

/**
 * Images and voice messages this young download by themselves on any connection (sync,
 * missing-media check); older ones only on Wi-Fi (user, 2026-12-20) or when the user taps them, so
 * a login on mobile data does not pull 60 days of media at once (user, 2026-11-29).
 */
val MEDIA_AUTO_DOWNLOAD_WINDOW = 7.days

/** How long the server keeps image and voice files after sending (server: `MediaRetentionService.MEDIA_RETENTION`). */
val MEDIA_KEPT_ON_SERVER = 60.days

/**
 * Whether the media of a message sent at [sendDateMillis] downloads by itself: a young one always,
 * an older one still on the server only [onWifi].
 */
fun isInMediaAutoDownloadWindow(sendDateMillis: Long, nowMillis: Long, onWifi: Boolean): Boolean {
    val age = nowMillis - sendDateMillis
    return age <= MEDIA_AUTO_DOWNLOAD_WINDOW.inWholeMilliseconds ||
        (onWifi && age <= MEDIA_KEPT_ON_SERVER.inWholeMilliseconds)
}

/**
 * Whether the media of this message may be loaded without a tap. Never that of a [Message.viewOnce] message of
 * somebody else: until it is opened, nothing of it is on this device or in a backup of it (user, 2027-01-02).
 * Keywords: download, automatic, tap, file, view once, media
 */
fun Message.loadsWithoutTap(): Boolean = !viewOnce || myMessage

/**
 * Whether an image message has a picture to show: its file is on this device, or it can still be
 * loaded (on the server, not deleted there). Deleted on the server and not here: it never comes.
 * Never a [Message.viewOnce] picture of somebody else, also when its file is here: only a tap in the
 * chat opens it.
 * Keywords: picture, image, viewable, viewer, shared content, view once, expired
 */
fun Message.isViewableImage(): Boolean =
    (!viewOnce || myMessage) && (!mediaPath.isNullOrEmpty() || (id != null && !mediaExpired))
