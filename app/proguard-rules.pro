# Proguard / R8 rules for SpacedRep
-keepattributes *Annotation*
-keepattributes Signature
-keepattributes SourceFile,LineNumberTable

# Strip debug/verbose logs from release binary (OWASP MASVS)
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
}

# Room Database Entities, TypeConverters and DAOs
-keepclassmembers class * {
    @androidx.room.* *;
}
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# SpacedRep Domain & Data Models
-keep class com.spacedrep.app.domain.model.** { *; }
-keep class com.spacedrep.app.data.local.entity.** { *; }
-keep class com.spacedrep.app.domain.analytics.** { *; }
-keep class com.spacedrep.app.core.algorithm.** { *; }
-keep class com.spacedrep.app.core.theme.** { *; }
-keep class com.spacedrep.app.service.notification.** { *; }
