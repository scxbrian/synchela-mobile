package ke.co.scxlabs.synchela.db

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import ke.co.scxlabs.synchela.data.local.DATABASE_NAME
import ke.co.scxlabs.synchela.data.local.DriverFactory

class IosDriverFactory : DriverFactory {
    override fun create(): SqlDriver = NativeSqliteDriver(SynchelaDatabase.Schema, DATABASE_NAME)
}
