package ke.co.scxlabs.synchela.data.local

import app.cash.sqldelight.db.SqlDriver
import ke.co.scxlabs.synchela.db.SynchelaDatabase

/** Each platform opens the SQLite file its own way; everything above this sees one database. */
interface DriverFactory {
    fun create(): SqlDriver
}

const val DATABASE_NAME = "synchela.db"

fun createDatabase(factory: DriverFactory): SynchelaDatabase = SynchelaDatabase(factory.create())

/**
 * Signing out must leave nothing behind: the cache holds the person's balances and payees,
 * and the next person to sign in on this device must not see them.
 */
fun SynchelaDatabase.wipe() {
    transaction {
        overviewQueries.deleteAll()
        transactionQueries.deleteAll()
        accountQueries.deleteAll()
        syncQueries.deleteAll()
        syncQueries.deleteAllState()
    }
}
