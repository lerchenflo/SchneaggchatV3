package org.lerchenflo.schneaggchatv3mp.datasource.network

import io.ktor.client.HttpClient
import io.ktor.client.content.ProgressListener
import io.ktor.client.plugins.onDownload
import io.ktor.client.plugins.onUpload
import io.ktor.client.plugins.timeout
import io.ktor.client.request.delete
import io.ktor.client.request.forms.FormBuilder
import io.ktor.client.request.forms.InputProvider
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.prepareGet
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.quote
import io.ktor.utils.io.exhausted
import io.ktor.utils.io.readRemaining
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.io.IOException
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.serialization.SerializationStrategy
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.datasource.network.util.catchNetworkErrors
import org.lerchenflo.schneaggchatv3mp.datasource.network.util.safeNetworkCall
import org.lerchenflo.schneaggchatv3mp.datasource.network.util.toDataResult
import org.lerchenflo.schneaggchatv3mp.datasource.preferences.Preferencemanager
import org.lerchenflo.schneaggchatv3mp.utilities.media.writeWholeFile

/**
 * [client] bound to the server the user configured: every call takes a server endpoint, builds
 * the full URL with [Preferencemanager.buildServerUrl] and maps the outcome through
 * [safeNetworkCall]. Shared by the classes that call the Schneaggchat server.
 */
class ServerClient(
    @PublishedApi internal val client: HttpClient,
    @PublishedApi internal val preferenceManager: Preferencemanager,
    @PublishedApi internal val logger: Logger,
) {

    /** [requestTimeoutMillis]: own limit for a call whose answer can be large; null keeps the client default. */
    suspend inline fun <reified T> safeGet(endpoint: String, requestTimeoutMillis: Long? = null): DataResult<T, DataError> {
        return safeNetworkCall(logger, "GET $endpoint") {
            client.get(preferenceManager.buildServerUrl(endpoint)) {
                if (requestTimeoutMillis != null) timeout { this.requestTimeoutMillis = requestTimeoutMillis }
            }
        }
    }

    /**
     * GETs a large file straight into [fileName] in [directory], piece by piece, so it is never whole
     * in memory. The file only exists once it arrived completely. [onProgress]: see [progressListener].
     * A full storage is [DataError.Unknown], not a network error: the app would count as offline.
     * Keywords: download, get, file, large, stream, pieces, save, storage, progress
     */
    suspend fun safeDownload(
        endpoint: String,
        directory: String,
        fileName: String,
        requestTimeoutMillis: Long,
        onProgress: (Float) -> Unit,
    ): DataResult<Unit, DataError> {
        val request = "GET $endpoint"
        return catchNetworkErrors(logger, request) {
            val url = preferenceManager.buildServerUrl(endpoint)
            withContext(Dispatchers.IO) {
                // prepareGet: a plain get() would load the whole body into memory first
                client.prepareGet(url) {
                    timeout { this.requestTimeoutMillis = requestTimeoutMillis }
                    onDownload(progressListener(onProgress))
                }.execute { response ->
                    response.toDataResult(logger, request) {
                        saveBody(directory, fileName)
                    }
                }
            }
        }
    }

    /** POSTs [body] as JSON. */
    suspend inline fun <reified T, reified R> safePost(
        endpoint: String,
        body: T
    ): DataResult<R, DataError> {
        return safeNetworkCall(logger, "POST $endpoint") {
            client.post(preferenceManager.buildServerUrl(endpoint)) {
                contentType(ContentType.Application.Json)
                setBody(body)
            }
        }
    }

    /**
     * POSTs a multipart form built by [parts]. [requestTimeoutMillis]: own limit for a large upload; null
     * keeps the client default. [onProgress]: see [progressListener].
     * Keywords: post, multipart, form, upload, file, timeout, progress
     */
    suspend inline fun <reified R> safePostMultipart(
        endpoint: String,
        requestTimeoutMillis: Long? = null,
        noinline onProgress: ((Float) -> Unit)? = null,
        crossinline parts: FormBuilder.() -> Unit
    ): DataResult<R, DataError> {
        return safeNetworkCall(logger, "POST $endpoint") {
            client.post(preferenceManager.buildServerUrl(endpoint)) {
                if (requestTimeoutMillis != null) timeout { this.requestTimeoutMillis = requestTimeoutMillis }
                if (onProgress != null) onUpload(progressListener(onProgress))
                setBody(MultiPartFormDataContent(formData { parts() }))
            }
        }
    }

    suspend inline fun <reified T> safeDelete(endpoint: String): DataResult<T, DataError> {
        return safeNetworkCall(logger, "DELETE $endpoint") {
            client.delete(preferenceManager.buildServerUrl(endpoint))
        }
    }
}

/**
 * Calls [onProgress] with the transferred part of a body, 0 to 1, many times a second. Never called when
 * the size is unknown.
 * Keywords: progress, percent, upload, download, transfer, listener
 */
@PublishedApi
internal fun progressListener(onProgress: (Float) -> Unit) = ProgressListener { transferred, total ->
    if (total != null && total > 0) onProgress((transferred.toFloat() / total).coerceAtMost(1f))
}

private const val DOWNLOAD_PIECE_BYTES = 64L * 1024

/**
 * Writes the body to [fileName] in [directory], in pieces of at most [DOWNLOAD_PIECE_BYTES]. Throws
 * [IOException] only when the connection fails; a file that can't be written throws [IllegalStateException].
 * Keywords: stream, body, write, pieces, download, save, storage full
 */
private suspend fun HttpResponse.saveBody(directory: String, fileName: String) {
    var receiving = false
    try {
        writeWholeFile(directory, fileName) { sink ->
            receiving = true
            val body = bodyAsChannel()
            while (!body.exhausted()) {
                val piece = body.readRemaining(DOWNLOAD_PIECE_BYTES)
                receiving = false
                piece.transferTo(sink)
                receiving = true
            }
            receiving = false
        }
    } catch (e: IOException) {
        if (receiving) throw e
        throw IllegalStateException("File not written: ${e.message}", e)
    }
}

/**
 * Appends a file part under [key], with its content type and file name.
 * Keywords: multipart, form, file, part, bytes, upload
 */
fun FormBuilder.appendFile(
    key: String,
    bytes: ByteArray,
    fileName: String,
    contentType: String,
) {
    append(key, bytes, filePartHeaders(fileName, contentType))
}

/**
 * Like [appendFile] for a large file: the file at [path] is read piece by piece while it is sent, so it
 * is never whole in memory. The receiver sees it as [fileName].
 * Keywords: multipart, form, file, part, upload, large, stream, path
 */
fun FormBuilder.appendStoredFile(
    key: String,
    path: String,
    fileName: String,
    contentType: String,
) {
    val file = Path(path)
    val size = SystemFileSystem.metadataOrNull(file)?.size
    append(key, InputProvider(size) { SystemFileSystem.source(file).buffered() }, filePartHeaders(fileName, contentType))
}

/**
 * The headers of a file part. The name is quoted, a quote in it can't end the header; control characters
 * are left out, Ktor refuses them.
 * Keywords: multipart, headers, file name, content type, quote
 */
private fun filePartHeaders(fileName: String, contentType: String): Headers = Headers.build {
    append(HttpHeaders.ContentType, contentType)
    append(HttpHeaders.ContentDisposition, "filename=${fileName.filterNot { it.isISOControl() }.quote()}")
}

/** Appends the `profilepic` file part the server reads profile and group pictures from. */
fun FormBuilder.appendProfilePic(
    bytes: ByteArray,
    fileName: String = "profile.jpg",
    contentType: String = "image/jpeg"
) {
    appendFile("profilepic", bytes, fileName, contentType)
}

/** Appends [value] as a JSON part under [key], encoded with [AppJson]. */
fun <T> FormBuilder.appendJsonPart(
    key: String,
    serializer: SerializationStrategy<T>,
    value: T,
) {
    append(
        key = key,
        value = AppJson.instance.encodeToString(serializer, value),
        headers = Headers.build {
            append(HttpHeaders.ContentType, ContentType.Application.Json.toString())
        }
    )
}
