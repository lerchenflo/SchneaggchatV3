package org.lerchenflo.schneaggchatv3mp.utilities.device

import kotlinx.serialization.Serializable

interface AppVersion {
    fun getVersionName(): String
    fun getVersionCode(): String
    fun isMobile(): Boolean
    fun isDesktop(): Boolean
    fun isAndroid(): Boolean
    fun isIOS(): Boolean

    fun getDeviceType(): DEVICETYPE

    //Human-readable name of the device this app is running on, e.g. "Flo's iPhone" or "Pixel 8"
    fun getDeviceName(): String

    /**
     * Whether the device is on Wi-Fi or another network without data costs (cable) right now, so
     * big background downloads may run (user, 2026-12-20/21). False on mobile data, a phone
     * hotspot and in Low Data Mode; desktop is always true.
     */
    fun isOnWifi(): Boolean
}

@Serializable
enum class DEVICETYPE {
    ANDROID,
    IOS,
    DESKTOP,
    WEB;
}
