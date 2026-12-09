package ke.co.scxlabs.synchela.db

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import ke.co.scxlabs.synchela.data.local.DATABASE_NAME
import ke.co.scxlabs.synchela.data.local.DriverFactory

class AndroidDriverFactory(private val context: Context) : DriverFactory {
    override fun create(): SqlDriver =
        AndroidSqliteDriver(SynchelaDatabase.Schema, context, DATABASE_NAME)
}
