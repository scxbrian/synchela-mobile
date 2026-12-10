package ke.co.scxlabs.synchela.ui.screens.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import ke.co.scxlabs.synchela.core.security.AppLock
import ke.co.scxlabs.synchela.core.security.BiometricKind
import ke.co.scxlabs.synchela.core.security.BiometricResult
import ke.co.scxlabs.synchela.ui.components.HubRow
import ke.co.scxlabs.synchela.ui.components.HubSwitch
import ke.co.scxlabs.synchela.ui.components.Keypad
import ke.co.scxlabs.synchela.ui.components.LocalToast
import ke.co.scxlabs.synchela.ui.components.PinBoxes
import ke.co.scxlabs.synchela.ui.components.Sheet
import ke.co.scxlabs.synchela.ui.components.StatusChip
import ke.co.scxlabs.synchela.ui.components.rememberPinEntry
import ke.co.scxlabs.synchela.ui.theme.Synchela
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

private enum class PinFlow { TURN_ON, CHANGE, TURN_OFF }

/** "App PIN", "Change PIN" and the biometrics switch, in Security & Account. */
@Composable
fun LockSettings(lock: AppLock = koinInject()) {
    val toast = LocalToast.current
    val scope = rememberCoroutineScope()
    val pinOn by lock.pinOn.collectAsState()
    val bioOn by lock.biometricsOn.collectAsState(initial = false)
    var flow by remember { mutableStateOf<PinFlow?>(null) }

    if (!lock.supported) {
        HubRow("App Lock", "PIN and Face ID arrive with the iPhone update", glyph = "shield", trailing = { StatusChip("Soon") })
        return
    }
    HubRow(
        "App PIN",
        if (pinOn) "On · asked for when you open the app" else "Lock SyncHela with a 4-digit PIN",
        glyph = "shield",
        onClick = { flow = if (pinOn) PinFlow.TURN_OFF else PinFlow.TURN_ON },
        trailing = { HubSwitch(pinOn, { flow = if (it) PinFlow.TURN_ON else PinFlow.TURN_OFF }) },
    )
    if (pinOn) HubRow("Change PIN", "Pick a new 4-digit PIN", glyph = "lock", onClick = { flow = PinFlow.CHANGE })
    if (lock.biometricKind == BiometricKind.NONE && lock.biometricsNeedEnrolment) {
        HubRow(
            "Unlock with fingerprint",
            "Add a fingerprint in your phone's Settings first, then come back here",
            glyph = "fingerprint",
            trailing = { HubSwitch(false, {}, enabled = false) },
        )
    }
    if (lock.biometricKind != BiometricKind.NONE) {
        val label = lock.label()
        HubRow(
            "Unlock with ${label.lowercase().replaceFirstChar { it.uppercase() }}",
            if (pinOn) "Opens SyncHela without typing your PIN" else "Turn on App PIN first",
            glyph = if (lock.biometricKind == BiometricKind.FACE) "face" else "fingerprint",
            trailing = {
                HubSwitch(bioOn, { on ->
                    if (!on) {
                        lock.setBiometrics(false)
                    } else {
                        scope.launch {
                            when (val r = lock.confirmBiometrics()) {
                                BiometricResult.Success -> { lock.setBiometrics(true); toast("$label is on.") }
                                is BiometricResult.Failed -> toast(r.message)
                                BiometricResult.Cancelled -> Unit
                            }
                        }
                    }
                }, enabled = pinOn)
            },
        )
    }

    flow?.let { f -> PinFlowSheet(f, lock) { done -> flow = null; done?.let(toast) } }
}

/**
 * Our keypad in a sheet. Turning on: new PIN, then again. Changing: current, new, again.
 * Turning off: current only.
 */
@Composable
private fun PinFlowSheet(flow: PinFlow, lock: AppLock, onClose: (message: String?) -> Unit) {
    val colors = Synchela.colors
    val scope = rememberCoroutineScope()
    var step by remember { mutableStateOf(if (flow == PinFlow.TURN_ON) 1 else 0) } // 0 current, 1 new, 2 confirm
    var first by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val entry = rememberPinEntry(if (step == 0) lock.pinLength else 4)
    val title = when (flow) {
        PinFlow.TURN_ON -> "Set your PIN"
        PinFlow.CHANGE -> "Change PIN"
        PinFlow.TURN_OFF -> "Turn off App PIN"
    }
    val prompt = when (step) {
        0 -> "Enter your current PIN"
        1 -> "Choose a 4-digit PIN"
        else -> "Enter it again to confirm"
    }

    Sheet(title, { onClose(null) }) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Synchela.space.s3)) {
            Text(prompt, color = colors.ink2, fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.SemiBold)
            PinBoxes(entry.length, entry.digits.length, entry.error, entry.shake)
            Text(message ?: " ", color = colors.negInk, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.SemiBold)
            Keypad(
                onDigit = { d ->
                    entry.type(d) { pin ->
                        message = null
                        when (step) {
                            0 -> if (!lock.checkPin(pin)) {
                                entry.wrong(); message = "That isn't your current PIN."
                            } else if (flow == PinFlow.TURN_OFF) {
                                lock.turnOff(); onClose("App PIN is off.")
                            } else {
                                entry.reset(); step = 1
                            }
                            1 -> if (pin.toSet().size == 1 || pin in WEAK) {
                                entry.wrong(); message = "Too easy to guess. Try another."
                            } else {
                                first = pin; entry.reset(); step = 2
                            }
                            else -> if (pin != first) {
                                entry.wrong(); message = "The PINs didn't match. Start again."; step = 1
                            } else {
                                busy = true
                                scope.launch {
                                    lock.setPin(pin).fold(
                                        onSuccess = { onClose(if (flow == PinFlow.TURN_ON) "App PIN is on." else "PIN changed.") },
                                        onFailure = { e -> busy = false; entry.wrong(); message = e.message; step = 1 },
                                    )
                                }
                            }
                        }
                    }
                },
                onDelete = entry::delete,
                enabled = !busy,
            )
        }
    }
}

private val WEAK = setOf("1234", "4321", "0123", "1212", "2580", "1122", "6969", "1004", "2000")
