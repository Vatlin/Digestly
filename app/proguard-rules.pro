# Intolerance Tracker ProGuard rules

# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keepclassmembers class * {
    @androidx.room.* <methods>;
}

# Hilt / Dagger / WorkManager
-keep @dagger.hilt.android.lifecycle.HiltViewModel class * extends androidx.lifecycle.ViewModel
-keep @dagger.hilt.InstallIn class *
-keep @dagger.Module class *
-keep class * extends androidx.work.ListenableWorker
-keep class com.intolerance.tracker.worker.FodmapReminderWorker { *; }

# Vico (the library ships consumer rules; only suppress warnings here)
-dontwarn com.patrykandpatrick.vico.**

# Enums deserialized via valueOf() at runtime
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep source file names and line numbers so Play crash reports stay readable
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
