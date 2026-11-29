# RdpSync ProGuard rules

# Room
-keepattributes InnerClasses
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keepclassmembers class * { @androidx.room.Dao *; }
-keepclassmembers class * extends androidx.room.RoomDatabase {
    abstract *;
}
-dontwarn androidx.room.paging.*

# Gson
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.rdp.sync.data.** { *; }

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }

# Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# Native JNI methods
-keepclasseswithmembernames class * { native <methods>; }
-keepclassmembers class com.rdp.sync.network.RdpConnector {
    public static void onRemoteClipboardText(java.lang.String);
}
-keep class com.rdp.sync.network.RdpConnector { *; }
