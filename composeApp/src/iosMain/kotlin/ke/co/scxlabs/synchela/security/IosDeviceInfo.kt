package ke.co.scxlabs.synchela.security

import ke.co.scxlabs.synchela.core.security.DeviceInfo
import platform.UIKit.UIDevice

/** UIDevice.name is what the person called their phone, which is exactly what belongs here. */
class IosDeviceInfo : DeviceInfo {
    override val name: String
        get() = UIDevice.currentDevice.name.ifBlank { UIDevice.currentDevice.model }.take(80)
}
