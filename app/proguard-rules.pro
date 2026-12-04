# Keep all app package classes and members for release builds
-keep class com.xx.attocalc.** { *; }
-keepclassmembers class com.xx.attocalc.** { *; }

# Google Mobile Ads Keep Rules
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-dontwarn com.google.android.gms.ads.**
-dontwarn com.google.android.gms.**
-keep class com.google.android.gms.ads.** { *; }
-keep class com.google.android.gms.common.** { *; }
-keep class com.google.android.gms.dynamite.** { *; }
-keep class com.google.ads.** { *; }
