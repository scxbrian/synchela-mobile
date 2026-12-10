package ke.co.scxlabs.synchela.core.network

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.plugins.timeout
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.http.encodedPath
import io.ktor.http.takeFrom
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import ke.co.scxlabs.synchela.core.security.TokenStore

/**
* The only place in the app that performs HTTP. Everything above it sees typed results and
* [ApiError].
*
* Authentication is a bearer token with scope "mobile": the API's `current_user` accepts one
* on every protected endpoint, and a bearer request is exempt from the browser Origin check,
* so no cookie or CSRF handling is needed here.
*/
class ApiClient(
private val http: HttpClient,
private val baseUrl: String,
private val tokens: TokenStore,
private val json: Json = DefaultJson,
) {
private val _unauthorized = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

/** Emits when the server rejected our token. The app signs out and shows the login screen. */
val unauthorized: SharedFlow<Unit> = _unauthorized

suspend fun <T> get(
    path: String,
    serializer: DeserializationStrategy<T>,
    query: Map<String, String?> = emptyMap(),
): T = decode(exchange(HttpMethod.Get, path, query, null), serializer)

suspend fun <T> post(
    path: String,
    serializer: DeserializationStrategy<T>,
    body: JsonObject? = null,
    query: Map<String, String?> = emptyMap(),
): T = decode(exchange(HttpMethod.Post, path, query, body), serializer)

suspend fun <T> patch(
    path: String,
    serializer: DeserializationStrategy<T>,
    body: JsonObject? = null,
): T = decode(exchange(HttpMethod.Patch, path, emptyMap(), body), serializer)

suspend fun <T> put(
    path: String,
    serializer: DeserializationStrategy<T>,
    body: JsonObject,
): T = decode(exchange(HttpMethod.Put, path, emptyMap(), body), serializer)

/** DELETE, used to revoke this device's own token on sign-out. */
suspend fun delete(path: String) {
    exchange(HttpMethod.Delete, path, emptyMap(), null)
}

/** A file and form fields as multipart/form-data, with a longer time limit than other calls. */
suspend fun <T> upload(path: String, serializer: DeserializationStrategy<T>, fields: Map<String, String>, file: UploadFile?): T {
    val form = io.ktor.client.request.forms.MultiPartFormDataContent(
        io.ktor.client.request.forms.formData {
            fields.forEach { (k, v) -> append(k, v) }
            if (file != null) {
                append(
                    "file", file.bytes,
                    io.ktor.http.Headers.build {
                        append(io.ktor.http.HttpHeaders.ContentType, file.mimeType)
                        append(io.ktor.http.HttpHeaders.ContentDisposition, "filename=\"${file.name.replace("\"", "")}\"")
                    },
                )
            }
        },
    )
    return decode(exchange(HttpMethod.Post, path, emptyMap(), null, form), serializer)
}

/** For endpoints whose body we do not care about. */
suspend fun postIgnoringBody(path: String, body: JsonObject? = null) {
    exchange(HttpMethod.Post, path, emptyMap(), body)
}

private suspend fun exchange(
    method: HttpMethod,
    path: String,
    query: Map<String, String?>,
    body: JsonObject?,
    form: io.ktor.client.request.forms.MultiPartFormDataContent? = null,
): String {
    if (baseUrl.isBlank()) throw ApiError.NotConfigured()

    val response = try {
        http.request {
            this.method = method
            url {
                takeFrom(baseUrl)
                encodedPath = "/api$path"
                query.forEach { (key, value) -> if (value != null) parameters.append(key, value) }
            }
            tokens.current()?.let { headers.append("Authorization", "Bearer $it") }
            if (body != null) {
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(JsonObject.serializer(), body))
            }
            if (form != null) {
                setBody(form)
                timeout { requestTimeoutMillis = 120_000L }
            }
        }
    } catch (cancelled: CancellationException) {
        throw cancelled // the screen went away; not a failure
    } catch (timeout: HttpRequestTimeoutException) {
        throw ApiError.Timeout()
    } catch (unreachable: Throwable) {
        throw ApiError.Network()
    }

    val text = response.bodyAsText()
    val status = response.status.value

    // A wrong password (or App PIN) is also a 401, but that is an answer to a question, not a
    // lost session, so those calls are left to their caller.
    if (status == 401 && path !in ANSWER_401) {
        _unauthorized.tryEmit(Unit)
    }
    if (status !in 200..299) {
        val (code, message) = errorFrom(text, status)
        throw ApiError.Http(status, code, if (status == 402) withoutUpsell(message) else message)
    }
    return text
}

private fun <T> decode(text: String, serializer: DeserializationStrategy<T>): T =
    try {
        json.decodeFromString(serializer, text)
    } catch (malformed: Throwable) {
        throw ApiError.BadResponse()
    }

/** The API answers `{"error": {"code", "message"}}`; FastAPI's own errors use `detail`. */
private fun errorFrom(text: String, status: Int): Pair<String, String> {
    val fallback = "error" to "Request failed ($status)."
    if (text.isBlank()) return fallback
    return try {
        val root = json.parseToJsonElement(text).jsonObject
        val error = root["error"]?.jsonObject
        val code = error?.get("code")?.jsonPrimitive?.content ?: "error"
        val message = error?.get("message")?.jsonPrimitive?.content
            ?: root["detail"]?.jsonPrimitive?.content
            ?: fallback.second
        code to message
    } catch (unreadable: Throwable) {
        fallback
    }
}

companion object {
    private val ANSWER_401 = setOf("/auth/login", "/auth/register", "/auth/pin/verify", "/auth/oauth/google/native", "/auth/oauth/apple/native")

    val DefaultJson: Json = Json {
        ignoreUnknownKeys = true   // the server may add fields before the app knows them
        explicitNulls = false
        isLenient = true
    }
}
}

/** A picked file on its way to the server. */
class UploadFile(val name: String, val mimeType: String, val bytes: ByteArray)

/**
 * Plan-limit messages from the server end with "Upgrade to Pro for…". Store rules don't allow
 * a call to buy inside the app, so that part becomes a plain statement of what Pro includes.
 */
internal fun withoutUpsell(message: String): String = message.trim()
    .replace("Upgrade to Pro for ", "Pro includes ")
    .replace("—upgrade to Pro to ", ". Pro lets you ")
    .replace(" upgrade to Pro to ", " Pro lets you ")
