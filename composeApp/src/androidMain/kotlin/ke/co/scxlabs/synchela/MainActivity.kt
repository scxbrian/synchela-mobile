package ke.co.scxlabs.synchela

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import ke.co.scxlabs.synchela.core.security.AppLock
import ke.co.scxlabs.synchela.security.CurrentActivity
import org.koin.android.ext.android.inject

/** A FragmentActivity because the system biometric prompt attaches to one. */
class MainActivity : FragmentActivity() {
    private val lock: AppLock by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        CurrentActivity.set(this)
        setContent { App() }
    }

    override fun onStart() {
        super.onStart()
        CurrentActivity.set(this)
        lock.onForeground()
    }

    override fun onStop() {
        lock.onBackground()
        super.onStop()
    }

    override fun onDestroy() {
        if (CurrentActivity.get() === this) CurrentActivity.set(null)
        super.onDestroy()
    }
}
