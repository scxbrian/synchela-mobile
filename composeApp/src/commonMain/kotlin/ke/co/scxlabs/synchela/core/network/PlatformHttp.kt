package ke.co.scxlabs.synchela.core.network

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig

/**
 * The HTTP client on each platform's own engine (OkHttp on Android, NSURLSession on iOS).
 *
 * Both must keep no cookies. The app authenticates with a bearer token only; if a session
 * cookie ever rode along, the API would treat the call as a browser request and refuse it
 * for having no Origin header.
 */
expect fun platformHttpClient(config: HttpClientConfig<*>.() -> Unit): HttpClient
