package ke.co.scxlabs.synchela

import android.app.Application
import ke.co.scxlabs.synchela.di.initKoin
import org.koin.android.ext.koin.androidContext

class SynchelaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin(apiBase = BuildConfig.API_BASE) {
            androidContext(this@SynchelaApplication)
        }
        // Anything left from the last session (an unfinished backfill, SMS caught offline)
        // carries on as soon as the app opens.
        // Off the main thread: building it opens the database, which would delay the first frame.
        Thread {
            org.koin.core.context.GlobalContext.get().get<ke.co.scxlabs.synchela.core.sms.SmsCapture>().startSending()
        }.start()
    }
}
