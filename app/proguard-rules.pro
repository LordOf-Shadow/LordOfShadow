# Lord of Shadow — Release ProGuard / R8 Rules
# Keep Jetpack Compose, DataStore, and game domain models intact if minification is enabled.

-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable

# Preserve GLES renderer & shader callbacks referenced by GLSurfaceView
-keep class com.lordofshadow.core.graphics.gl.** { *; }

# Preserve game simulation & checkpoint models
-keep class com.lordofshadow.game.gameplay.** { *; }
-keep class com.lordofshadow.core.common.** { *; }

# AndroidX DataStore Preferences protobuf classes
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}

# Silence harmless warnings for optional Kotlin coroutines debug agent
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
