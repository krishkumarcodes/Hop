# HOP ProGuard / R8 Rules
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Room & AndroidX Webkit
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Tor & IPtProxy (Go JNI)
-keep class org.torproject.** { *; }
-keep class net.freehaven.tor.control.** { *; }
-keep class IPtProxy.** { *; }
-keep class go.** { *; }
-dontwarn org.torproject.**
-dontwarn IPtProxy.**
-dontwarn go.**
-dontwarn androidx.webkit.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn javax.annotation.**
