# Keep kotlinx.serialization serializers and Retrofit service interfaces intact in R8 release builds
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keep,includedescriptorclasses class com.aero.travel.data.**$$serializer { *; }
-keepclassmembers class com.aero.travel.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.aero.travel.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep interface com.aero.travel.data.**.*Api { *; }
