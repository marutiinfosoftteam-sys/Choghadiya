# Firebase, Google Mobile Ads and UMP ship their own consumer R8 rules.

# AppsFlyer (recommended by AppsFlyer for minified builds)
-keep class com.appsflyer.** { *; }
-keep class kotlin.jvm.internal.** { *; }
-dontwarn com.appsflyer.**

# Google Play Install Referrer (read reflectively by AppsFlyer)
-keep public class com.android.installreferrer.** { *; }

# Keep file / line info so Crashlytics stack traces stay readable after R8.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Room databases (WorkManager, used by the Ads SDK) are created reflectively via their
# generated *_Impl class and its no-arg constructor.
-keep class * extends androidx.room.RoomDatabase { <init>(); }
