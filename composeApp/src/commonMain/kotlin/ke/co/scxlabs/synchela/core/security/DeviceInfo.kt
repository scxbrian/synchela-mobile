package ke.co.scxlabs.synchela.core.security

/**
 * A human-readable name for this device. It becomes the API token's `device_name`, which is
 * what the person sees in Settings when deciding which device to sign out, so it has to be
 * recognisable ("Pixel 9", "iPhone 15") rather than an opaque id.
 */
interface DeviceInfo {
    val name: String
}
