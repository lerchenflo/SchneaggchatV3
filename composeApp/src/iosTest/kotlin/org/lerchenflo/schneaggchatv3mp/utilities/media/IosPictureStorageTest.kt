package org.lerchenflo.schneaggchatv3mp.utilities.media

/** Runs on the simulator, in the test process's own Documents folder, not in the app's. */
class IosPictureStorageTest : PictureStorageTest() {
    override val pictureManager: PictureManager = IosPictureManager()
}
