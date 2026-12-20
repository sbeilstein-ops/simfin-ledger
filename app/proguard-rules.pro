# Keep kotlinx.serialization DTOs and serializers if R8 minification is enabled
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.simfinledger.app.data.remote.**$$serializer { *; }
-keepclassmembers class com.simfinledger.app.data.remote.** {
    *** Companion;
}
-keepclasseswithmembers class com.simfinledger.app.data.remote.** {
    kotlinx.serialization.KSerializer serializer(...);
}
