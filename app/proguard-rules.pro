# Keep kotlinx.serialization & Supabase data classes
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class id.sakinah.taaruf.data.model.**$$serializer { *; }
-keepclassmembers class id.sakinah.taaruf.data.model.** {
    *** Companion;
}
-keepclasseswithmembers class id.sakinah.taaruf.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
