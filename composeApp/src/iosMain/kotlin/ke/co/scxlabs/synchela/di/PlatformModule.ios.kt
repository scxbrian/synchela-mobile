package ke.co.scxlabs.synchela.di

import ke.co.scxlabs.synchela.core.security.DeviceInfo
import ke.co.scxlabs.synchela.core.security.TokenStore
import ke.co.scxlabs.synchela.data.local.DriverFactory
import ke.co.scxlabs.synchela.db.IosDriverFactory
import ke.co.scxlabs.synchela.security.IosDeviceInfo
import ke.co.scxlabs.synchela.security.KeychainTokenStore
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single<TokenStore> { KeychainTokenStore() }
    single<DriverFactory> { IosDriverFactory() }
    single<DeviceInfo> { IosDeviceInfo() }
    single<ke.co.scxlabs.synchela.core.security.Biometrics> { ke.co.scxlabs.synchela.security.IosBiometrics() }
    single<ke.co.scxlabs.synchela.core.security.PinVault> { ke.co.scxlabs.synchela.security.IosPinVault() }
    single<ke.co.scxlabs.synchela.core.sms.BackgroundSend> { ke.co.scxlabs.synchela.core.sms.IosBackgroundSend() }
    single<ke.co.scxlabs.synchela.core.notify.Notifier> { ke.co.scxlabs.synchela.core.notify.IosNotifier() }
    single<ke.co.scxlabs.synchela.core.sms.SmsInbox> { ke.co.scxlabs.synchela.core.sms.IosSmsInbox() }
    single<ke.co.scxlabs.synchela.core.scan.ReceiptReader> { ke.co.scxlabs.synchela.core.scan.IosReceiptReader() }
    single<ke.co.scxlabs.synchela.core.security.SocialSignIn> { ke.co.scxlabs.synchela.security.IosSocialSignIn() }
}
