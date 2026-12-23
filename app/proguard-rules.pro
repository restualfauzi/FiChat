# FiChat production ProGuard / R8 rules

# Preserve line numbers and source file names for crash reporting
-keepattributes SourceFile,LineNumberTable
-keepattributes Signature,*Annotation*,EnclosingMethod,InnerClasses

# Keep FiChat domain & Room models used for serialization and reflection
-keep class com.visentastudio.fichat.domain.model.** { *; }
-keep class com.visentastudio.fichat.data.local.entity.** { *; }
-keep class com.visentastudio.fichat.data.pro.** { *; }
-keep class com.visentastudio.fichat.data.ai.** { *; }

# Firebase Auth & Realtime Database
-keepattributes *Annotation*
-keepclassmembers class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
-keepclassmembers class * {
    @com.google.firebase.database.PropertyName <fields>;
    @com.google.firebase.database.PropertyName <methods>;
}

# Google Play Services (Nearby Connections, Location, Auth, Ads/AdMob)
-keep class com.google.android.gms.common.** { *; }
-keep class com.google.android.gms.nearby.** { *; }
-keep class com.google.android.gms.location.** { *; }
-keep class com.google.android.gms.auth.** { *; }
-keep class com.google.android.gms.ads.** { *; }
-keep public class com.google.android.gms.ads.initialization.** { *; }
-keep public class com.google.android.gms.ads.rewarded.** { *; }
-dontwarn com.google.android.gms.**

# Google Play Billing Library
-keep class com.android.billingclient.api.** { *; }
-dontwarn com.android.billingclient.**

# Google Play In-App Updates
-keep class com.google.android.play.core.appupdate.** { *; }
-keep class com.google.android.play.core.install.** { *; }
-dontwarn com.google.android.play.core.**

# LiteRT-LM (On-device AI JNI)
-keep class com.google.ai.edge.litertlm.** { *; }
-keepclasseswithmembernames class com.google.ai.edge.litertlm.** {
    native <methods>;
}
-dontwarn com.google.ai.edge.litertlm.**

# OSMDroid offline maps
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**
-dontwarn org.metalev.multitouch.**

# ZXing QR scanner/generator
-keep class com.google.zxing.** { *; }
-keep class com.journeyapps.barcodescanner.** { *; }
-dontwarn com.google.zxing.**

# AndroidX Security Crypto / Tink
-keep class com.google.crypto.tink.** { *; }
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**

# AndroidX Room & WorkManager
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Coil image loading
-dontwarn okhttp3.**
-dontwarn okio.**
