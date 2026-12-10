package ke.co.scxlabs.synchela.core.security

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOneOrNull
import ke.co.scxlabs.synchela.core.network.ApiError
import ke.co.scxlabs.synchela.core.time.Nairobi
import ke.co.scxlabs.synchela.data.remote.SynchelaApi
import ke.co.scxlabs.synchela.db.SynchelaDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

/** How an unlock attempt went. */
sealed interface Unlock {
    data object Opened : Unlock
    data class Wrong(val attemptsLeft: Int) : Unlock
    /** Too many wrong tries; wait [seconds]. */
    data class Wait(val seconds: Int) : Unlock
}

/**
 * The PIN / biometric lock. The person stays signed in; the lock only hides the app until
 * they prove it's them. It closes when the app starts and after a minute in the background.
 */
class AppLock(
    private val vault: PinVault,
    private val biometrics: Biometrics,
    private val api: SynchelaApi,
    private val db: SynchelaDatabase,
) {
    private val _locked = MutableStateFlow(vault.supported && vault.isSet())
    val locked: StateFlow<Boolean> = _locked.asStateFlow()

    private val _pinOn = MutableStateFlow(vault.supported && vault.isSet())
    val pinOn: StateFlow<Boolean> = _pinOn.asStateFlow()

    val biometricsOn: Flow<Boolean> = db.syncQueries.getState(KEY_BIO).asFlow()
        .mapToOneOrNull(Dispatchers.Default).map { it?.state_value == "true" && biometrics.kind() != BiometricKind.NONE }

    val supported: Boolean get() = vault.supported
    val biometricKind: BiometricKind get() = biometrics.kind()
    val biometricsNeedEnrolment: Boolean get() = biometrics.needsEnrolment()
    val pinLength: Int get() = vault.length().takeIf { it in 4..6 } ?: 4

    private var backgroundedAt: Long? = null
    private var wrong = 0
    private var waitUntil = 0L

    fun onBackground() {
        backgroundedAt = Nairobi.nowEpochMillis()
    }

    fun onForeground() {
        val since = backgroundedAt ?: return
        backgroundedAt = null
        if (_pinOn.value && Nairobi.nowEpochMillis() - since > AWAY_MS) _locked.value = true
    }

    /** Checked here first so it works offline; the server is asked only when this copy says no. */
    suspend fun unlockWithPin(pin: String): Unlock {
        val now = Nairobi.nowEpochMillis()
        if (now < waitUntil) return Unlock.Wait(((waitUntil - now) / 1000).toInt() + 1)
        if (vault.matches(pin)) return opened()
        val server = try {
            api.verifyPin(pin)
            true
        } catch (e: ApiError) {
            if (e is ApiError.Http && e.status == 429) {
                waitUntil = now + 15 * 60_000L
                return Unlock.Wait(15 * 60)
            }
            false
        }
        if (server) {
            vault.set(pin) // changed on another device
            return opened()
        }
        wrong += 1
        if (wrong >= MAX_WRONG) {
            wrong = 0
            waitUntil = now + 30_000L
            return Unlock.Wait(30)
        }
        return Unlock.Wrong(MAX_WRONG - wrong)
    }

    suspend fun unlockWithBiometrics(): BiometricResult {
        val result = biometrics.authenticate("Unlock SyncHela", "Confirm it's you")
        if (result == BiometricResult.Success) opened()
        return result
    }

    /** Turns the lock on, or changes the PIN. Needs a connection: the server keeps the PIN too. */
    suspend fun setPin(pin: String): Result<Unit> = try {
        api.setPin(pin)
        vault.set(pin)
        _pinOn.value = true
        Result.success(Unit)
    } catch (e: ApiError) {
        Result.failure(Exception(if (e.isOffline) "You're offline. Setting a PIN needs a connection." else e.message ?: "Could not set the PIN."))
    }

    /** Turning the lock off asks for the PIN first; this just clears it. */
    fun turnOff() {
        vault.clear()
        setBiometrics(false)
        _pinOn.value = false
        _locked.value = false
    }

    fun checkPin(pin: String) = vault.matches(pin)

    fun setBiometrics(on: Boolean) {
        db.syncQueries.putState(KEY_BIO, on.toString(), Nairobi.nowEpochMillis())
    }

    suspend fun confirmBiometrics(): BiometricResult = biometrics.authenticate("Turn on ${label()}", "Confirm it's you")

    fun label(): String = when (biometrics.kind()) {
        BiometricKind.FACE -> "Face unlock"
        BiometricKind.FINGERPRINT -> "Fingerprint"
        else -> "Biometrics"
    }

    /** Signing out removes the lock with everything else. */
    fun forget() = turnOff()

    private fun opened(): Unlock {
        wrong = 0
        _locked.value = false
        return Unlock.Opened
    }

    private companion object {
        const val KEY_BIO = "lock.biometrics"
        const val AWAY_MS = 60_000L
        const val MAX_WRONG = 5
    }
}
