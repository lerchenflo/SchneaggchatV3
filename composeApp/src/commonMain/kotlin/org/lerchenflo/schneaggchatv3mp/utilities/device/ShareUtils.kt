package org.lerchenflo.schneaggchatv3mp.utilities.device

import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import org.koin.mp.KoinPlatform
import org.lerchenflo.schneaggchatv3mp.utilities.ui.SnackbarManager
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.copied_to_clipboard

interface ShareUtils {

    //Share a string (On android open popup and share in specific app, ios the same)
    fun shareString(string: String)
    
    //Open mail client with mailto link
    fun openMailClient(recipient: String, subject: String = "", body: String = "")

    //Copy text to clipboard
    fun copyToClipboard(text: String)

    //Open a lat/long location in the device's maps app
    fun openLocationInMaps(lat: Double, long: Double, label: String = "")

    //Open the phone dialer, pre-filled with the given number
    fun openPhoneDialer(phoneNumber: String)

    //Open the device's calendar app with a new event pre-filled, ready for the user to confirm
    fun addEventToCalendar(title: String, description: String = "", location: String = "", startDateMillis: Long, endDateMillis: Long?)

    /**
     * Opens the file at [path], a stored file without its real name, as [fileName]: Android in the app the
     * user picks, desktop in its usual app, iPhone in the system's preview. A program starts at once on
     * desktop, without a question (user, 2027-01-01).
     * @return false when there is no app for it or the file is gone
     * Keywords: open, file, view, preview, app
     */
    suspend fun openFile(path: String, fileName: String): Boolean

    /**
     * Passes the file at [path] on to another app as [fileName]. Desktop has no share menu, there it goes
     * into the clipboard like [shareString].
     * @return false when it did not work
     * Keywords: share, file, send, app, clipboard
     */
    suspend fun shareFile(path: String, fileName: String): Boolean

    /**
     * Saves a copy of the file at [path] as [fileName] in the Downloads folder; on iPhone the user picks
     * the place in Files, closing that window without saving counts as true.
     * @return false when it did not work
     * Keywords: save, file, download, downloads, copy, export
     */
    suspend fun saveFile(path: String, fileName: String): Boolean

}

/**
 * Copies [text] to the system clipboard and shows a confirmation snackbar. Used from message
 * long-press "copy" (chat) as well as the map's location/user info cards.
 */
fun copyToClipboard(text: String) {
    val shareUtils = KoinPlatform.getKoin().get<ShareUtils>()
    shareUtils.copyToClipboard(text)

    runBlocking {
        val copied = getString(Res.string.copied_to_clipboard) + ": "
        SnackbarManager.showMessage(copied + text)
    }

}
