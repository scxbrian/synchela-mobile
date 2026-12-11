# R8 rules for SyncHela. The libraries (kotlinx.serialization, Ktor, Koin, SQLDelight, WorkManager)
# ship their own; these cover what is ours.

# Crash reports should still name our classes and lines.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Ktor and OkHttp mention optional platforms that Android doesn't have.
-dontwarn org.slf4j.**
-dontwarn java.lang.management.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# WorkManager builds the worker by name.
-keep class ke.co.scxlabs.synchela.core.sms.SmsSendWorker { <init>(...); }
