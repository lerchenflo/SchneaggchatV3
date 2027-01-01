package org.lerchenflo.schneaggchatv3mp.utilities.device

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.Intent.ACTION_SEND
import android.content.Intent.EXTRA_TEXT
import android.content.Intent.FLAG_ACTIVITY_NEW_TASK
import android.net.Uri
import android.os.Environment
import android.provider.CalendarContract
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.lerchenflo.schneaggchatv3mp.utilities.media.GallerySave
import org.lerchenflo.schneaggchatv3mp.utilities.media.copyIntoMediaStore
import java.io.File

class AndroidShareUtils(private val context: Context) : ShareUtils {
    
    override fun shareString(string: String) {
        val sendIntent = Intent().apply {
            action = ACTION_SEND
            putExtra(EXTRA_TEXT, string)
            type = "text/plain"
        }
        val shareIntent = Intent.createChooser(sendIntent, null)
        shareIntent.addFlags(FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(shareIntent)
    }
    
    override fun openMailClient(recipient: String, subject: String, body: String) {
        val mailtoUri = "mailto:$recipient".let { uri ->
            val params = mutableListOf<String>()
            if (subject.isNotEmpty()) params.add("subject=${Uri.encode(subject)}")
            if (body.isNotEmpty()) params.add("body=${Uri.encode(body)}")
            if (params.isNotEmpty()) "$uri?${params.joinToString("&")}" else uri
        }
        
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse(mailtoUri)
            addFlags(FLAG_ACTIVITY_NEW_TASK)
        }
        
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            // Fallback: try generic email intent
            try {
                val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "message/rfc822"
                    putExtra(Intent.EXTRA_EMAIL, arrayOf(recipient))
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                    putExtra(Intent.EXTRA_TEXT, body)
                    addFlags(FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallbackIntent)
            } catch (e2: Exception) {
                println("No mail client available on this device: ${e2.message}")
            }
        }
    }
    
    override fun copyToClipboard(text: String) {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        manager.setPrimaryClip(ClipData.newPlainText("text", text))
    }

    override fun openLocationInMaps(lat: Double, long: Double, label: String) {
        val query = if (label.isNotEmpty()) "$lat,$long(${Uri.encode(label)})" else "$lat,$long"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$long?q=$query")).apply {
            addFlags(FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            try {
                val webIntent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$long")
                ).apply { addFlags(FLAG_ACTIVITY_NEW_TASK) }
                context.startActivity(webIntent)
            } catch (e2: Exception) {
                println("No app available to open location: ${e2.message}")
            }
        }
    }

    override fun openPhoneDialer(phoneNumber: String) {
        val intent = Intent(Intent.ACTION_DIAL, "tel:${Uri.encode(phoneNumber)}".toUri()).apply {
            addFlags(FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            println("No dialer app available on this device: ${e.message}")
        }
    }

    override fun addEventToCalendar(title: String, description: String, location: String, startDateMillis: Long, endDateMillis: Long?) {
        val intent = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI).apply {
            putExtra(CalendarContract.Events.TITLE, title)
            putExtra(CalendarContract.Events.DESCRIPTION, description)
            putExtra(CalendarContract.Events.EVENT_LOCATION, location)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startDateMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endDateMillis ?: (startDateMillis + 3_600_000L)) //Event ends one hour after starting that it is not nearly invisible for the user
            addFlags(FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            println("No calendar app available on this device: ${e.message}")
        }
    }

    override suspend fun openFile(path: String, fileName: String): Boolean = startWithFile(path, fileName) { uri ->
        Intent(Intent.ACTION_VIEW).setDataAndType(uri, mimeTypeOf(fileName))
    }

    override suspend fun shareFile(path: String, fileName: String): Boolean = startWithFile(path, fileName) { uri ->
        val send = Intent(ACTION_SEND).apply {
            type = mimeTypeOf(fileName)
            putExtra(Intent.EXTRA_STREAM, uri)
            // The share menu passes the read permission on only for what is in here
            clipData = ClipData.newRawUri(fileName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        Intent.createChooser(send, null)
    }

    override suspend fun saveFile(path: String, fileName: String): Boolean = withContext(Dispatchers.IO) {
        context.copyIntoMediaStore(
            sourceFile = File(path),
            collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI,
            folder = Environment.DIRECTORY_DOWNLOADS,
            displayName = fileName,
            mimeType = mimeTypeOf(fileName),
        ) == GallerySave.SAVED
    }

    /**
     * Starts the intent [build] makes for the file at [path]. The other app gets to read only this file,
     * and sees it as [fileName]. False when no app takes it or the file is gone.
     * Keywords: intent, file, uri, provider, permission, start, app
     */
    private fun startWithFile(path: String, fileName: String, build: (Uri) -> Intent): Boolean {
        val file = File(path)
        if (!file.exists()) return false
        return try {
            val uri = FileProvider.getUriForFile(context, context.packageName + FILE_PROVIDER_SUFFIX, file, fileName)
            context.startActivity(build(uri).addFlags(FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION))
            true
        } catch (e: Exception) {
            println("No app available for the file: ${e.message}")
            false
        }
    }

    /**
     * The type Android knows for the ending of [fileName], the general one for an unknown ending.
     * Keywords: mime type, file, ending, extension
     */
    private fun mimeTypeOf(fileName: String): String =
        MimeTypeMap.getSingleton().getMimeTypeFromExtension(fileName.substringAfterLast('.', "").lowercase())
            ?: "application/octet-stream"
}

/** After the package name: the provider in the app's manifest that hands out sent files. */
private const val FILE_PROVIDER_SUFFIX = ".files"
