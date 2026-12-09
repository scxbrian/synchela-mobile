package ke.co.scxlabs.synchela.core.network

/**
 * The same error taxonomy the web client uses (js/api/client.js). The distinctions matter to
 * the UI: a timeout offers "try again", a network failure switches to cached data, and an
 * HTTP error carries the server's own message, which is written for the user to read.
 */
sealed class ApiError(message: String) : Exception(message) {

    /** No API base address is configured in this build. */
    class NotConfigured(message: String = "No backend is configured for this build.") : ApiError(message)

    /** The server did not answer in time. */
    class Timeout(message: String = "The server took too long to respond.") : ApiError(message)

    /** The device could not reach the server at all: aeroplane mode, no data, DNS, TLS. */
    class Network(message: String = "Can't reach the server.") : ApiError(message)

    /** The server answered with a non-2xx status. [code] is the API's own error code. */
    class Http(
        val status: Int,
        val code: String,
        message: String,
    ) : ApiError(message)

    /** A 2xx answer that was not the JSON we expected. */
    class BadResponse(message: String = "The server sent an unreadable response.") : ApiError(message)

    val isOffline: Boolean get() = this is Network || this is Timeout
}
