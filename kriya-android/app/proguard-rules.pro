# Kriya Breathing release keep rules (v0.2.0).
# Compose, Glance, WorkManager and DataStore ship their own consumer
# rules; this file covers app-level reflection surfaces and optional
# dependencies so R8 stays safe as slices land.

# --- App entry points reached by the framework / manifest -------------
-keep class com.kriyabreathing.app.MainActivity { *; }
-keep class com.kriyabreathing.app.platform.SessionForegroundService { *; }
-keep class com.kriyabreathing.app.notifications.*Receiver { *; }
-keep class com.kriyabreathing.app.widget.KriyaWidgetReceiver { *; }
-keep class * extends androidx.work.ListenableWorker { <init>(android.content.Context, androidx.work.WorkerParameters); }
-keep class * extends androidx.glance.appwidget.GlanceAppWidget { *; }

# --- Play Billing (monetization slice) --------------------------------
# Safe when the dependency is absent: -dontwarn + keep on a package
# that may not exist is a no-op for R8.
-keep class com.android.billingclient.** { *; }
-dontwarn com.android.billingclient.**

# --- Optional / transitive surfaces -----------------------------------
-dontwarn androidx.work.**
-dontwarn androidx.glance.**
-dontwarn org.jetbrains.kotlinx.coroutines.**

# Data classes serialized by hand (diary JSON codec is manual, no
# reflection) — keep names stable anyway for future content packs.
-keep class com.kriyabreathing.app.data.DiaryEntry { *; }
-keep class com.kriyabreathing.app.data.SavedRoutine { *; }
-keep class com.kriyabreathing.app.data.RoutineSegment { *; }

# Enums used in when() switches across slices.
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
