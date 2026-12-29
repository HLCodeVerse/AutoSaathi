# ==============================================================================
# AutoSaathi Release R8 / ProGuard Hardening & Keep Rules
# ==============================================================================

# Aggressive package flattening, access modification & overload obfuscation
-repackageclasses 'o'
-allowaccessmodification
-overloadaggressively
-renamesourcefileattribute SourceFile

# Strip line numbers & local debug logs in release APK
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
}

# Preserve WebView JavascriptInterface methods (used by Razorpay Checkout SDK)
-keepattributes JavascriptInterface
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Razorpay Checkout SDK
-keepclassmembers class * implements com.razorpay.PaymentResultListener {
    public void onPaymentSuccess(java.lang.String);
    public void onPaymentError(int, java.lang.String);
}
-keepclassmembers class * implements com.razorpay.PaymentResultWithDataListener {
    public void onPaymentSuccess(java.lang.String, com.razorpay.PaymentData);
    public void onPaymentError(int, java.lang.String, com.razorpay.PaymentData);
}
-keep class com.razorpay.** { *; }
-dontwarn com.razorpay.**

# Kotlinx Serialization (all @Serializable models, serializers & enums)
-keepclassmembers class ** {
    @kotlinx.serialization.Serializable *;
}
-keep @kotlinx.serialization.Serializable class * {
    *;
}
-keepclassmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class *$$serializer {
    *;
}
-keep,includedescriptorclasses class *$$serializer { *; }
-keepclassmembers class * {
    *** Companion;
}
-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer();
}
-dontwarn kotlinx.serialization.**

# Room Database & Entities / DAOs
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class com.example.data.local.*_Impl { *; }
-dontwarn androidx.room.**

# WorkManager workers (instantiated by reflection via WorkManager)
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.Worker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Supabase-kt & Ktor Client Engine
-keep class io.github.jan.supabase.** { *; }
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**
-dontwarn io.github.jan.supabase.**
-dontwarn org.slf4j.**
-dontwarn java.lang.instrument.**
-dontwarn sun.misc.**

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# OSMDroid, ZXing & Biometric
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**
-keep class com.google.zxing.** { *; }
-keep class androidx.biometric.** { *; }
# Google Play Services Auth (Phone Number Hint)
-keep class com.google.android.gms.auth.api.identity.** { *; }
-dontwarn com.google.android.gms.auth.**

# Keep @Keep annotated symbols explicitly
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}
