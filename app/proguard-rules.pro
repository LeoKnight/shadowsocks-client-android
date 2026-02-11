# sing-box
-keep class io.nekohasekai.** { *; }
-keep class libcore.** { *; }

# Gson
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.shadow.client.core.model.** { *; }
-keep class com.shadow.client.core.database.entity.** { *; }

# Retrofit
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**

# Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
