# ProGuard rules for AttoCalc (100% 1-to-1 copy of XRayDBPocket)
-keep class com.xx.attocalc.** { *; }
-keepclassmembers class com.xx.attocalc.** { *; }

# Google Mobile Ads Keep Rules
-keep class com.google.android.gms.ads.** { *; }
-dontwarn com.google.android.gms.ads.**
