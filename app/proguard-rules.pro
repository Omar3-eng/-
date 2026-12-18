# Add project specific ProGuard rules here.
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep Firestore data models and enums intact if minification is enabled
-keep @androidx.annotation.Keep class * { *; }
-keep class com.example.data.model.** { *; }
-keepclassmembers class com.example.data.model.** { *; }
-keepclassmembers enum com.example.data.model.** { *; }
