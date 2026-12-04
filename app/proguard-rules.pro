# ProGuard rules for AttoCalc (matching XRayDBPocket)
-keep class com.xx.attocalc.** { *; }
-keepclassmembers class com.xx.attocalc.** { *; }

# Google Mobile Ads Keep Rules
-keep class com.google.android.gms.ads.** { *; }
-dontwarn com.google.android.gms.ads.**
