# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.

# Keep line number information for debugging stack traces in production
-keepattributes SourceFile,LineNumberTable
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepattributes *Annotation*

# Keep Firestore data models and UserPreferences models so reflection-based
# DocumentSnapshot.toObject() serialization/deserialization works with isMinifyEnabled = true
-keep class com.example.data.model.** { *; }
-keep class com.example.data.preferences.** { *; }

# Keep FirebaseFirestore and Google Play Services classes
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
}
