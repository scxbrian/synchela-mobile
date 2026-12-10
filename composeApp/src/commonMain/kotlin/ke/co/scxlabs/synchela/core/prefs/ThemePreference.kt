package ke.co.scxlabs.synchela.core.prefs

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOneOrNull
import ke.co.scxlabs.synchela.core.time.Nairobi
import ke.co.scxlabs.synchela.db.SynchelaDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Light or dark. SYSTEM follows the phone, which is the default, as on the web. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/**
 * The person's appearance choice, kept on this device (the web keeps it in localStorage, also
 * per device). Stored in sync_state beside the other small device values.
 */
class ThemePreference(private val db: SynchelaDatabase) {
    val mode: Flow<ThemeMode> = db.syncQueries.getState(KEY)
        .asFlow()
        .mapToOneOrNull(Dispatchers.Default)
        .map { row -> ThemeMode.entries.firstOrNull { it.name == row?.state_value } ?: ThemeMode.SYSTEM }

    fun set(mode: ThemeMode) {
        db.syncQueries.putState(KEY, mode.name, Nairobi.nowEpochMillis())
    }

    private companion object {
        const val KEY = "pref.theme"
    }
}
