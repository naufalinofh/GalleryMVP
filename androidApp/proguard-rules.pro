# Add project specific ProGuard rules here.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

# Keep Serializer classes
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep data classes for serialization
-keep,includedescriptorclasses class com.gallerymvp.domain.models.**$$serializer { *; }
-keepclassmembers class com.gallerymvp.domain.models.** {
    *** Companion;
}
-keepclasseswithmembers class com.gallerymvp.domain.models.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# ExoPlayer
-keep class com.google.android.exoplayer2.** { *; }
-keep interface com.google.android.exoplayer2.** { *; }
