# ChronoBeat R8 Full-Mode ProGuard Rules

-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

# Kotlinx Serialization
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keep,includedescriptorclasses class com.northfield.chronobeat.**$$serializer { *; }
-keepclassmembers class com.northfield.chronobeat.** {
    *** Companion;
}
-keepclasseswithmembers class com.northfield.chronobeat.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep enum com.northfield.chronobeat.domain.model.** { *; }

# Room Database Entities, DAOs & Generated Impl
-keep class * extends androidx.room.RoomDatabase {
    <init>();
}
-keep @androidx.room.Entity class com.northfield.chronobeat.** { *; }
-keep @androidx.room.Dao interface com.northfield.chronobeat.** { *; }

# Google Play Billing Library v8
-keep class com.android.billingclient.** { *; }

# Firebase AI Logic, Auth & Firestore
-keep class com.google.firebase.ai.** { *; }
-keep class com.google.firebase.auth.** { *; }
-keep class com.google.firebase.firestore.** { *; }
-keepclassmembers class com.northfield.chronobeat.data.remote.** { *; }

# Jetpack Glance AppWidget
-keep class androidx.glance.** { *; }
-keep class com.northfield.chronobeat.widget.** { *; }
