package org.lerchenflo.schneaggchatv3mp.utilities.device

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.Desktop
import java.awt.Toolkit
import java.awt.datatransfer.Clipboard
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException
import java.io.File
import java.net.URI
import java.net.URLEncoder
import java.nio.file.Files
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

class DesktopShareUtils : ShareUtils {
    override fun shareString(string: String) {
        try {
            val stringSelection = StringSelection(string)
            val clipboard: Clipboard = Toolkit.getDefaultToolkit().systemClipboard
            clipboard.setContents(stringSelection, null)
        } catch (e: Exception) {
            println("Failed to copy to clipboard: ${e.message}")
        }
    }
    
    override fun openMailClient(recipient: String, subject: String, body: String) {
        try {
            val mailtoUri = "mailto:$recipient".let { uri ->
                val params = mutableListOf<String>()
                if (subject.isNotEmpty()) params.add("subject=${URLEncoder.encode(subject, "UTF-8").replace("+", "%20")}")
                if (body.isNotEmpty()) params.add("body=${URLEncoder.encode(body, "UTF-8").replace("+", "%20")}")
                if (params.isNotEmpty()) "$uri?${params.joinToString("&")}" else uri
            }
            
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.MAIL)) {
                Desktop.getDesktop().mail(URI(mailtoUri))
            } else {
                // Fallback: try to open with default browser
                if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                    Desktop.getDesktop().browse(URI(mailtoUri))
                } else {
                    println("No mail client or browser available to handle mailto URL")
                    println("Mailto link: $mailtoUri")
                }
            }
        } catch (e: Exception) {
            println("Failed to open mail client: ${e.message}")
            // As a last resort, print the mailto link for manual use
            val mailtoUri = "mailto:$recipient".let { uri ->
                val params = mutableListOf<String>()
                if (subject.isNotEmpty()) params.add("subject=$subject")
                if (body.isNotEmpty()) params.add("body=$body")
                if (params.isNotEmpty()) "$uri?${params.joinToString("&")}" else uri
            }
            println("Please use this link manually: $mailtoUri")
        }
    }
    
    override fun copyToClipboard(text: String) {
        val systemClipboard = java.awt.Toolkit.getDefaultToolkit().systemClipboard
        systemClipboard.setContents(java.awt.datatransfer.StringSelection(text), null)
    }

    override fun openLocationInMaps(lat: Double, long: Double, label: String) {
        val url = "https://www.google.com/maps/search/?api=1&query=$lat,$long"
        if (!openUri(url)) {
            println("[ShareUtils.jvm] No handler available to open location: $url")
        }
    }

    override fun openPhoneDialer(phoneNumber: String) {
        try {
            val url = "tel:$phoneNumber"
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI(url))
            } else {
                println("No app available to open dialer: $url")
            }
        } catch (e: Exception) {
            println("Failed to open phone dialer: ${e.message}")
        }
    }

    override fun addEventToCalendar(title: String, description: String, location: String, startDateMillis: Long, endDateMillis: Long?) {
        try {
            val formatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC)
            val start = formatter.format(Instant.ofEpochMilli(startDateMillis))
            val end = formatter.format(Instant.ofEpochMilli(endDateMillis ?: (startDateMillis + 3_600_000L)))

            val icsContent = buildString {
                appendLine("BEGIN:VCALENDAR")
                appendLine("VERSION:2.0")
                appendLine("BEGIN:VEVENT")
                appendLine("SUMMARY:${icsEscape(title)}")
                if (description.isNotEmpty()) appendLine("DESCRIPTION:${icsEscape(description)}")
                if (location.isNotEmpty()) appendLine("LOCATION:${icsEscape(location)}")
                appendLine("DTSTART:$start")
                appendLine("DTEND:$end")
                appendLine("END:VEVENT")
                appendLine("END:VCALENDAR")
            }

            val file = File.createTempFile("event", ".ics")
            file.writeText(icsContent)
            file.deleteOnExit()

            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop().open(file)
            } else {
                println("No app available to open calendar file: ${file.absolutePath}")
            }
        } catch (e: Exception) {
            println("Failed to add event to calendar: ${e.message}")
        }
    }

    override suspend fun openFile(path: String, fileName: String): Boolean = onFile("open") {
        val file = namedCopy(path, fileName)
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
            Desktop.getDesktop().open(file)
            true
        } else {
            launchWithSystem(file.absolutePath)
        }
    }

    override suspend fun shareFile(path: String, fileName: String): Boolean = onFile("share") {
        val files = listOf(namedCopy(path, fileName))
        val content = object : Transferable {
            override fun getTransferDataFlavors(): Array<DataFlavor> = arrayOf(DataFlavor.javaFileListFlavor)
            override fun isDataFlavorSupported(flavor: DataFlavor): Boolean = flavor == DataFlavor.javaFileListFlavor
            override fun getTransferData(flavor: DataFlavor): Any =
                if (isDataFlavorSupported(flavor)) files else throw UnsupportedFlavorException(flavor)
        }
        Toolkit.getDefaultToolkit().systemClipboard.setContents(content, null)
        true
    }

    override suspend fun saveFile(path: String, fileName: String): Boolean = onFile("save") {
        val downloads = File(System.getProperty("user.home"), "Downloads").apply { mkdirs() }
        File(path).copyTo(unusedFile(downloads, File(fileName).name))
        true
    }

    /**
     * Runs [action] off the main thread, false (and a log line with [name]) when it throws.
     * Keywords: file, run, background, catch, error, log
     */
    private suspend fun onFile(name: String, action: () -> Boolean): Boolean = withContext(Dispatchers.IO) {
        try {
            action()
        } catch (e: Exception) {
            println("[ShareUtils.jvm] Could not $name the file: ${e.message}")
            false
        }
    }

    /**
     * A copy of the stored file with its real name for other programs, deleted when the app closes.
     * Keywords: copy, file, name, temporary, open, share
     */
    private fun namedCopy(path: String, fileName: String): File {
        val folder = Files.createTempDirectory("schneaggchat").toFile().apply { deleteOnExit() }
        return File(path).copyTo(File(folder, File(fileName).name)).apply { deleteOnExit() }
    }

    /**
     * [name] in [folder], with a number in front of its ending when that file exists: "bill (1).pdf".
     * Keywords: file, name, unused, unique, number, downloads
     */
    private fun unusedFile(folder: File, name: String): File {
        val wanted = File(folder, name)
        val ending = wanted.extension.let { if (it.isEmpty()) "" else ".$it" }
        return generateSequence(0) { it + 1 }
            .map { number -> if (number == 0) wanted else File(folder, "${wanted.nameWithoutExtension} ($number)$ending") }
            .first { !it.exists() }
    }
}

private fun icsEscape(text: String): String {
    return text.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace("\n", "\\n")
}

private val osName: String = System.getProperty("os.name")?.lowercase().orEmpty()

/**
 * Opens [uri] with the OS's default handler. On Linux java.awt.Desktop reports
 * [Desktop.Action.BROWSE] as unsupported unless the JDK finds gio/gvfs desktop integration, so
 * the AWT path silently does nothing there - hence the native launcher fallback.
 */
private fun openUri(uri: String): Boolean {
    if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
        try {
            Desktop.getDesktop().browse(URI(uri))
            return true
        } catch (e: Exception) {
            println("[ShareUtils.jvm] Desktop.browse failed: ${e.message}")
        }
    }

    return launchWithSystem(uri)
}

/**
 * Opens [target], a link or the path of a file, with the system's own launcher.
 * Keywords: open, link, file, launcher, system, xdg-open
 */
private fun launchWithSystem(target: String): Boolean {
    val launcher = when {
        osName.contains("win") -> listOf("rundll32", "url.dll,FileProtocolHandler", target)
        osName.contains("mac") -> listOf("open", target)
        else -> listOf("xdg-open", target)
    }

    return try {
        ProcessBuilder(launcher).start()
        true
    } catch (e: Exception) {
        println("[ShareUtils.jvm] ${launcher.first()} fallback failed: ${e.message}")
        false
    }
}
