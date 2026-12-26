# Keep QingLv AndroidViewModel constructors used by ViewModelProvider reflection
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(android.app.Application);
}

# Keep BroadcastReceiver and FileProvider components referenced in AndroidManifest
-keep class com.qinglv.health.data.ReminderReceiver { *; }

# Keep Kotlin metadata and coroutines internals cleanly
-keepattributes Signature, InnerClasses, EnclosingMethod
-dontwarn kotlinx.coroutines.**
