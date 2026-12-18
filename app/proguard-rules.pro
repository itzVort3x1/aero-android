# Keep kotlinx.serialization models, companion serializers, and Retrofit APIs intact in R8 release builds
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keep,includedescriptorclasses class com.aero.travel.data.**$$serializer { *; }
-keep @kotlinx.serialization.Serializable class com.aero.travel.data.** { *; }
-keepclassmembers class com.aero.travel.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.aero.travel.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep interface com.aero.travel.data.**.*Api { *; }
