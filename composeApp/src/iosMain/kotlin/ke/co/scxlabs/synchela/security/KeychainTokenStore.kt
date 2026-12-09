package ke.co.scxlabs.synchela.security

import ke.co.scxlabs.synchela.core.security.TokenStore
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFDictionaryRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData
import kotlin.concurrent.Volatile

/**
 * The mobile token in the iOS Keychain.
 *
 * `AfterFirstUnlockThisDeviceOnly` is the deliberate choice: background refresh needs the
 * token while the phone is locked, but it must not travel to a new device in an iCloud or
 * device-to-device restore — a transferred token would be a working credential on hardware the
 * server never issued it to.
 *
 * This is the one file in the scaffold written against an API that cannot be type-checked
 * without an iOS toolchain. Verify it first when the iOS target builds.
 */
@OptIn(ExperimentalForeignApi::class)
class KeychainTokenStore(
    private val service: String = "ke.co.scxlabs.synchela",
    private val account: String = "mobile_token",
) : TokenStore {

    @Volatile
    private var cached: String? = null

    override fun current(): String? {
        cached?.let { return it }

        val query = CFDictionaryCreateMutable(null, 5, null)
        CFDictionaryAddValue(query, kSecClass, kSecClassGenericPassword)
        CFDictionaryAddValue(query, kSecAttrService, CFBridgingRetain(service as NSString))
        CFDictionaryAddValue(query, kSecAttrAccount, CFBridgingRetain(account as NSString))
        CFDictionaryAddValue(query, kSecReturnData, kCFBooleanTrue)
        CFDictionaryAddValue(query, kSecMatchLimit, kSecMatchLimitOne)

        return memScoped {
            val result = alloc<CFTypeRefVar>()
            val status = SecItemCopyMatching(query as CFDictionaryRef, result.ptr)
            if (status != errSecSuccess) return@memScoped null

            val data = CFBridgingRelease(result.value) as? NSData ?: return@memScoped null
            val token = NSString.create(data, NSUTF8StringEncoding) as String?
            cached = token
            token
        }
    }

    override fun save(token: String) {
        clear() // the Keychain refuses a duplicate rather than replacing it

        val data = (token as NSString).dataUsingEncoding(NSUTF8StringEncoding) ?: return
        val item = CFDictionaryCreateMutable(null, 5, null)
        CFDictionaryAddValue(item, kSecClass, kSecClassGenericPassword)
        CFDictionaryAddValue(item, kSecAttrService, CFBridgingRetain(service as NSString))
        CFDictionaryAddValue(item, kSecAttrAccount, CFBridgingRetain(account as NSString))
        CFDictionaryAddValue(item, kSecValueData, CFBridgingRetain(data))
        CFDictionaryAddValue(item, kSecAttrAccessible, kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly)

        SecItemAdd(item as CFDictionaryRef, null)
        cached = token
    }

    override fun clear() {
        val query = CFDictionaryCreateMutable(null, 3, null)
        CFDictionaryAddValue(query, kSecClass, kSecClassGenericPassword)
        CFDictionaryAddValue(query, kSecAttrService, CFBridgingRetain(service as NSString))
        CFDictionaryAddValue(query, kSecAttrAccount, CFBridgingRetain(account as NSString))
        SecItemDelete(query as CFDictionaryRef)
        cached = null
    }
}
