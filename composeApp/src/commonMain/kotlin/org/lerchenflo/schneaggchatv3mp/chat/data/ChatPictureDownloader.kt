package org.lerchenflo.schneaggchatv3mp.chat.data

import org.lerchenflo.schneaggchatv3mp.GROUPPROFILEPICTURE_FILE_NAME
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.chat.data.local.ChatLocalDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.ChatRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.datasource.network.util.MediaDownloadThrottle
import org.lerchenflo.schneaggchatv3mp.datasource.network.util.trackConnectivity
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureManager
import org.lerchenflo.schneaggchatv3mp.utilities.media.versionedPictureName

/** Downloads GROUP chat pictures and stores their local paths. A DIRECT chat shows its partner's user picture. */
class ChatPictureDownloader(
    private val chatLocalDataSource: ChatLocalDataSource,
    private val chatRemoteDataSource: ChatRemoteDataSource,
    private val pictureManager: PictureManager,
    private val mediaDownloadThrottle: MediaDownloadThrottle,
    private val loggingRepository: Logger,
) {

    suspend fun download(chatIds: List<String>) {
        chatIds.forEach { chatId ->
            val savefilename = chatId + GROUPPROFILEPICTURE_FILE_NAME
            when (val picture = mediaDownloadThrottle.download { chatRemoteDataSource.getProfilePicForChatId(chatId) }.trackConnectivity()) {
                is DataResult.Error<*> -> loggingRepository.logWarning("Profilepic error for chatid $chatId")
                is DataResult.Success<ByteArray> -> {
                    pictureManager.savePictureToStorage(picture.data, savefilename)
                    chatLocalDataSource.updateChatProfilePicUrl(chatId, versionedPictureName(savefilename))
                }
            }
        }
    }
}
