package org.lerchenflo.schneaggchatv3mp.chat.data

import kotlinx.coroutines.flow.first
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.ErrorChannel
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.app.reportGallerySave
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository
import org.lerchenflo.schneaggchatv3mp.utilities.device.AppVersion
import org.lerchenflo.schneaggchatv3mp.utilities.media.GallerySave
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureManager
import org.lerchenflo.schneaggchatv3mp.utilities.media.saveAsShown

/**
 * Copies a received image into the phone gallery after its first download, when "Save received
 * images to gallery" is on for this device. Skipped: Desktop, own images, re-downloads of an image
 * that was already on this device, and images sent before the start time (so the login sync or a
 * reinstall never floods the gallery). A copy that does not work shows an error popup every time
 * (user, 2026-12-21): nobody waits for this copy, so it reports its own failure.
 */
class ReceivedImageGallerySaver(
    private val pictureManager: PictureManager,
    private val settingsRepository: SettingsRepository,
    private val appVersion: AppVersion,
    private val logger: Logger,
    private val errorChannel: ErrorChannel,
) {

    /**
     * Fixes the start time if it is not set yet. Called at the start of every message sync, so it
     * is set right after login, before the first new image arrives.
     */
    suspend fun ensureStartSet() {
        settingsRepository.getReceivedImagesGalleryStart()
    }

    /**
     * Copies a received picture into the phone's gallery if the user wants that, never a view-once one. With its
     * texts and drawings painted in, as the chat shows it (user, 2027-01-02).
     * [storedMessage] is the row as it was before the download; [filePath] the downloaded picture.
     * Keywords: gallery, save, received, picture, image, copy
     */
    suspend fun saveIfWanted(storedMessage: Message, filePath: String) {
        if (!shouldSave(storedMessage)) return
        val result = pictureManager.saveAsShown(filePath) { pictureManager.saveToGallery(it, "Schneaggchat_${storedMessage.id}") }
        if (result != GallerySave.SAVED) {
            logger.logWarning("Received image ${storedMessage.id}: gallery copy failed ($result)")
            errorChannel.reportGallerySave(result)
        }
    }

    private suspend fun shouldSave(message: Message): Boolean {
        val ownId = SessionCache.requireLoggedIn()?.userId ?: return false
        return appVersion.isMobile() &&
            message.senderId != ownId &&
            !message.viewOnce &&
            message.mediaPath.isNullOrBlank() &&
            settingsRepository.getSaveReceivedImagesToGalleryFlow().first() &&
            message.getSendDateAsLong() >= settingsRepository.getReceivedImagesGalleryStart()
    }
}
