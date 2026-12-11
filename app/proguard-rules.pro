# Keep application models for Firebase Firestore & JSON serialization
-keep class com.example.model.** { *; }
-keepclassmembers class com.example.model.** { *; }

# Keep Room entities, DAOs, and database
-keep class com.example.data.local.** { *; }
-keepclassmembers class com.example.data.local.** { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }

# Keep BuildConfig and @Keep annotated classes
-keep class com.example.BuildConfig { *; }
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep <fields>;
    @androidx.annotation.Keep <methods>;
}

# Preserve annotations & generics for Firestore, Room, and Credential Manager
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Credential Manager & Google Identity
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Firebase & gRPC ServiceLoader providers
-keep class com.google.firebase.** { *; }
-keep class io.grpc.** { *; }

# Suppress harmless warnings from optional transitive references
-dontwarn javax.annotation.**
-dontwarn javax.naming.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn sun.misc.Unsafe
-dontwarn kotlin.reflect.**
-dontwarn com.squareup.okhttp.**
