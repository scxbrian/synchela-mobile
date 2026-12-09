package ke.co.scxlabs.synchela.security

import android.os.Build
import ke.co.scxlabs.synchela.core.security.DeviceInfo

/** "Pixel 9" rather than a serial: this is what Settings shows beside "sign out". */
class AndroidDeviceInfo : DeviceInfo {
    override val name: String
        get() = listOfNotNull(Build.MANUFACTURER?.takeIf { Build.MODEL?.startsWith(it) == false }, Build.MODEL)
            .joinToString(" ")
            .ifBlank { "Android device" }
            .take(80)
}
