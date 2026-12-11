package ke.co.scxlabs.synchela.data.repository

import ke.co.scxlabs.synchela.core.network.ApiError
import ke.co.scxlabs.synchela.core.security.DeviceInfo
import ke.co.scxlabs.synchela.core.security.TokenStore
import ke.co.scxlabs.synchela.core.time.Nairobi
import ke.co.scxlabs.synchela.data.local.wipe
import ke.co.scxlabs.synchela.data.remote.SynchelaApi
import ke.co.scxlabs.synchela.db.SynchelaDatabase
import ke.co.scxlabs.synchela.domain.model.Session
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Who is signed in, and the token that proves it.
 *
 * Offline-first changes what "signed in" means: the app must open to the person's data with
 * no network at all, so the stored token plus the remembered identity is enough to start.
 * /auth/me is a background confirmation, not a gate — only an actual 401 signs anyone out.
 */
class AuthRepository(
    private val api: SynchelaApi,
    private val tokens: TokenStore,
    private val db: SynchelaDatabase,
    private val device: DeviceInfo,
) {
    private val _session = MutableStateFlow<Session?>(null)
    val session: StateFlow<Session?> = _session.asStateFlow()

    /**
     * Called once at start-up. Returns the remembered session without waiting for the network.
     */
    fun restore(): Session? {
        if (tokens.current() == null) return null
        val remembered = readRemembered()
        _session.value = remembered
        return remembered
    }

    /** Confirms the token is still good. A 401 is the only reason to sign out. */
    suspend fun confirm(): ApiError? {
        if (tokens.current() == null) return null
        return try {
            val fresh = api.me().user
            var session = fresh.toSession()
            // Finished offline: the server hasn't heard yet. Keep it finished and tell it now.
            if (!session.onboarded && state(KEY_ONBOARDED) == "true" && state(KEY_USER_ID) == session.userId) {
                session = session.copy(onboarded = true)
                runCatching {
                    api.patchMe(kotlinx.serialization.json.buildJsonObject { put("onboarding_completed", kotlinx.serialization.json.JsonPrimitive(true)) })
                }
            }
            remember(session)
            _session.value = session
            null
        } catch (error: ApiError) {
            if (error is ApiError.Http && error.status == 401) signOutLocally()
            error
        }
    }

    suspend fun signIn(email: String, password: String): Result<Session> = runCatching {
        val name = sessionDeviceName()
        val answer = api.login(email.trim(), password, name)
        val token = answer.token
            ?: throw ApiError.BadResponse("The server did not issue a device token.")
        tokens.save(token)
        rememberDeviceName(name)
        val session = answer.user.toSession()
        remember(session)
        dropIntroAnswers()
        _session.value = session
        session
    }

    /**
     * Google or Apple. [keepIntro] is true from "Create account", where a new account picks up
     * the intro answers; signing in to an existing one drops them.
     */
    suspend fun signInWith(provider: String, idToken: String, displayName: String?, keepIntro: Boolean): Result<Session> = runCatching {
        val name = sessionDeviceName()
        val answer = api.nativeSignIn(provider, idToken, name, displayName)
        val token = answer.token ?: throw ApiError.BadResponse("The server did not issue a device token.")
        tokens.save(token)
        rememberDeviceName(name)
        val session = answer.user.toSession()
        remember(session)
        // A brand-new account (not onboarded yet) keeps the intro answers either way.
        if (!keepIntro && session.onboarded) dropIntroAnswers()
        _session.value = session
        session
    }

    suspend fun signUp(email: String, displayName: String, password: String): Result<Session> =
        runCatching {
            val name = sessionDeviceName()
            val answer = api.register(email.trim(), displayName.trim(), password, name)
            val token = answer.token
                ?: throw ApiError.BadResponse("The server did not issue a device token.")
            tokens.save(token)
            rememberDeviceName(name)
            val session = answer.user.toSession()
            remember(session)
            _session.value = session
            session
        }

    /**
     * Revokes the token server-side when possible, then clears the device either way: a person
     * signing out with no signal must still have their data removed from this phone.
     */
    suspend fun signOut() {
        val name = rememberedDeviceName()
        if (name != null) runCatching { api.revokeToken(name) }
        signOutLocally()
    }

    suspend fun forgotPassword(email: String): Result<Unit> = runCatching { api.forgotPassword(email.trim()) }

    /** Sets the new password with the emailed code, then signs in with it on this phone. */
    suspend fun resetPassword(email: String, code: String, newPassword: String): Result<Session> = runCatching {
        api.resetPassword(email.trim(), code, newPassword)
        signIn(email, newPassword).getOrThrow()
    }

    /** Sends a new verification code to the signed-in email. */
    suspend fun sendEmailCode(): Result<Unit> = runCatching { api.sendEmailCode() }

    suspend fun verifyEmail(code: String): Result<Unit> = runCatching { adopt(api.verifyEmail(code).user) }

    /** "Edit Display Name". */
    suspend fun updateName(name: String): Result<Unit> = runCatching {
        adopt(api.updateProfile(displayName = name.trim()).user)
    }

    /** [jpeg] is already square and small (see rememberPhotoPicker). */
    @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
    suspend fun setPhoto(jpeg: ByteArray): Result<Unit> = runCatching {
        adopt(api.setAvatar("data:image/jpeg;base64," + kotlin.io.encoding.Base64.encode(jpeg)).user)
    }

    suspend fun removePhoto(): Result<Unit> = runCatching { adopt(api.updateProfile(removeAvatar = true).user) }

    /** Other browser sessions end; this phone's device token keeps working. */
    suspend fun changePassword(current: String, new: String): Result<Unit> =
        runCatching { api.changePassword(current, new) }

    /** Erases the account on the server, then everything on this phone. */
    suspend fun deleteAccount(password: String?, confirmEmail: String?): Result<Unit> = runCatching {
        api.deleteAccount(password, confirmEmail)
        signOutLocally()
    }

    private fun adopt(user: ke.co.scxlabs.synchela.data.remote.UserDto) {
        val session = user.toSession()
        remember(session)
        _session.value = session
    }

    /**
     * "Infinix X6833 · 4F2A". The server keeps signed-out tokens and allows one row per name,
     * so signing in again under the bare phone name was refused (a 500). A fresh tag for each
     * sign-in keeps the name recognisable and never collides with an old one.
     */
    private fun sessionDeviceName(): String {
        val tag = (1..4).map { "0123456789ABCDEF"[kotlin.random.Random.nextInt(16)] }.joinToString("")
        return "${device.name.trim().take(70)} · $tag"
    }

    /**
     * Onboarding answers: goal, "how did you hear", and finally completed. Saved best-effort;
     * finishing works offline and is sent again the next time it can be.
     */
    suspend fun saveOnboarding(goal: String? = null, heardFrom: String? = null, heardDetail: String? = null, completed: Boolean = false) {
        val current = _session.value ?: return
        if (completed) {
            val done = current.copy(onboarded = true)
            remember(done)
            _session.value = done
        }
        runCatching {
            val body = kotlinx.serialization.json.buildJsonObject {
                if (goal != null) put("onboarding_goal", kotlinx.serialization.json.JsonPrimitive(goal))
                if (heardFrom != null) {
                    put("heard_from", kotlinx.serialization.json.JsonPrimitive(heardFrom))
                    if (!heardDetail.isNullOrBlank()) put("heard_from_detail", kotlinx.serialization.json.JsonPrimitive(heardDetail.trim().take(120)))
                }
                if (completed) put("onboarding_completed", kotlinx.serialization.json.JsonPrimitive(true))
            }
            val user = api.patchMe(body).user
            adopt(if (_session.value?.onboarded == true) user.copy(onboarding = user.onboarding?.copy(completed = true)) else user)
        }
    }

    /** Intro answers belong to the account about to be created; signing in to another drops them. */
    private fun dropIntroAnswers() = db.syncQueries.putState("onboarding.intro", null, Nairobi.nowEpochMillis())

    private fun signOutLocally() {
        tokens.clear()
        db.wipe()
        _session.value = null
    }

    private fun remember(session: Session) {
        val now = Nairobi.nowEpochMillis()
        db.syncQueries.putState(KEY_USER_ID, session.userId, now)
        db.syncQueries.putState(KEY_EMAIL, session.email, now)
        db.syncQueries.putState(KEY_NAME, session.displayName, now)
        db.syncQueries.putState(KEY_AVATAR, session.avatarUrl, now)
        db.syncQueries.putState(KEY_HAS_PASSWORD, session.hasPassword.toString(), now)
        db.syncQueries.putState(KEY_ONBOARDED, session.onboarded.toString(), now)
        db.syncQueries.putState(KEY_VERIFIED, session.emailVerified.toString(), now)
    }

    private fun readRemembered(): Session? {
        val id = state(KEY_USER_ID) ?: return null
        val email = state(KEY_EMAIL) ?: return null
        return Session(
            id, email, state(KEY_NAME), state(KEY_AVATAR), state(KEY_HAS_PASSWORD) != "false",
            onboarded = state(KEY_ONBOARDED) != "false",
            emailVerified = state(KEY_VERIFIED) != "false",
        )
    }

    private fun rememberDeviceName(name: String) =
        db.syncQueries.putState(KEY_DEVICE, name, Nairobi.nowEpochMillis())

    private fun rememberedDeviceName(): String? = state(KEY_DEVICE)

    private fun state(key: String): String? =
        db.syncQueries.getState(key).executeAsOneOrNull()?.state_value

    private companion object {
        const val KEY_USER_ID = "session.user_id"
        const val KEY_EMAIL = "session.email"
        const val KEY_AVATAR = "session.avatar"
        const val KEY_HAS_PASSWORD = "session.has_password"
        const val KEY_NAME = "session.display_name"
        const val KEY_DEVICE = "session.device_name"
        const val KEY_ONBOARDED = "session.onboarded"
        const val KEY_VERIFIED = "session.email_verified"
    }
}

private fun ke.co.scxlabs.synchela.data.remote.UserDto.toSession() =
    Session(
        id, email, displayName, avatarUrl, hasPassword,
        // An older server without the block: treat the account as set up.
        onboarded = onboarding?.completed ?: true,
        goal = onboarding?.goal,
        heardFromSaved = onboarding?.heardFrom != null,
        emailVerified = emailVerified,
    )
