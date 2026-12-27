# ProGuard / R8 rules for HACHIHI Remote
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

# Brand drivers and TV protocol adapters
-keep class com.hachihi.remote.brands.** { *; }
-keep interface com.hachihi.remote.network.TvDriver { *; }
-keep class com.hachihi.remote.network.AndroidTvRemoteDriver { *; }
-keep class com.hachihi.remote.network.TclDriverAdapter { *; }
-keep class com.hachihi.remote.network.CastDriverAdapter { *; }
-keep class com.hachihi.remote.network.AndroidTvRemoteClient** { *; }
-keep class com.hachihi.remote.network.AdbWifiClient** { *; }
-keep class com.hachihi.remote.network.RemoteProto** { *; }
-keep class com.hachihi.remote.network.DriverResult** { *; }
-keep class com.hachihi.remote.ir.** { *; }

# Android components (Manifest-registered Service / BroadcastReceiver)
-keep class com.hachihi.remote.network.CastForegroundService { *; }
-keep class com.hachihi.remote.scheduling.ScheduleReceiver { *; }

# Data models & enums persisted / exported via JSON
-keep class com.hachihi.remote.data.TvDevice { *; }
-keep class com.hachihi.remote.data.CatalogItem { *; }
-keep class com.hachihi.remote.data.IdentifySuggestion { *; }
-keep class com.hachihi.remote.data.DiscoveredDevice { *; }
-keep class com.hachihi.remote.data.ScanBatchSummary { *; }
-keep class com.hachihi.remote.data.ScanReport { *; }
-keep class com.hachihi.remote.data.AppShortcut { *; }
-keep class com.hachihi.remote.data.ScheduleEntry { *; }
-keep class com.hachihi.remote.data.LogEntry { *; }
-keep class com.hachihi.remote.data.FavoriteChannel { *; }
-keep class com.hachihi.remote.data.SceneAction { *; }
-keep class com.hachihi.remote.data.ParentalLockState { *; }
-keep class com.hachihi.remote.data.DeviceGroup { *; }
-keep class com.hachihi.remote.data.CastQueueItem { *; }
-keep class com.hachihi.remote.data.TclKeyStatus { *; }
-keep class com.hachihi.remote.data.TclDiagnosticReport { *; }
-keep class com.hachihi.remote.data.CommandFeedback { *; }
-keep class com.hachihi.remote.data.AppPreferences { *; }
-keepclassmembers enum com.hachihi.remote.data.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Update checker results
-keep class com.hachihi.remote.update.UpdateResult** { *; }

# Optional TLS providers referenced dynamically by OkHttp
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn javax.annotation.**

