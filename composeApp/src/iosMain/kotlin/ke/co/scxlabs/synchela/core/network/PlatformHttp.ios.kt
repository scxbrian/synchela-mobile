package ke.co.scxlabs.synchela.core.network

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.darwin.Darwin
import platform.Foundation.NSHTTPCookieAcceptPolicyNever

// NSURLSession stores and sends cookies by default (shared cookie storage). Turn that off
// so a Set-Cookie from the API can never turn our bearer calls into "browser" calls.
actual fun platformHttpClient(config: HttpClientConfig<*>.() -> Unit): HttpClient =
    HttpClient(Darwin) {
        engine {
            configureSession {
                HTTPShouldSetCookies = false
                HTTPCookieAcceptPolicy = NSHTTPCookieAcceptPolicyNever
                HTTPCookieStorage = null
            }
        }
        config()
    }
