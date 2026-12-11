package ke.co.scxlabs.synchela.di

import ke.co.scxlabs.synchela.core.security.DeviceInfo
import ke.co.scxlabs.synchela.core.security.TokenStore
import ke.co.scxlabs.synchela.data.local.DriverFactory
import ke.co.scxlabs.synchela.db.AndroidDriverFactory
import ke.co.scxlabs.synchela.security.AndroidDeviceInfo
import ke.co.scxlabs.synchela.security.AndroidTokenStore
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single<TokenStore> { AndroidTokenStore(androidContext()) }
    single<DriverFactory> { AndroidDriverFactory(androidContext()) }
    single<DeviceInfo> { AndroidDeviceInfo() }
    single<ke.co.scxlabs.synchela.core.security.Biometrics> { ke.co.scxlabs.synchela.security.AndroidBiometrics(androidContext()) }
    single<ke.co.scxlabs.synchela.core.security.PinVault> { ke.co.scxlabs.synchela.security.AndroidPinVault(androidContext()) }
    single<ke.co.scxlabs.synchela.core.sms.BackgroundSend> { ke.co.scxlabs.synchela.core.sms.AndroidBackgroundSend(androidContext()) }
    single<ke.co.scxlabs.synchela.core.notify.Notifier> { ke.co.scxlabs.synchela.core.notify.AndroidNotifier(androidContext()) }
    single<ke.co.scxlabs.synchela.core.sms.SmsInbox> { ke.co.scxlabs.synchela.core.sms.AndroidSmsInbox(androidContext()) }
    single<ke.co.scxlabs.synchela.core.scan.ReceiptReader> { ke.co.scxlabs.synchela.scan.AndroidReceiptReader() }
    single<ke.co.scxlabs.synchela.core.security.SocialSignIn> { ke.co.scxlabs.synchela.security.AndroidSocialSignIn(ke.co.scxlabs.synchela.BuildConfig.GOOGLE_WEB_CLIENT_ID) }
}
