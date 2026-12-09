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
    }
}
