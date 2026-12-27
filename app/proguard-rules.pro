-keepattributes *Annotation*,InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** { *; }
-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class dev.luci.launcher.model.**$$serializer { *; }
-keepclassmembers class dev.luci.launcher.model.** {
    *** Companion;
}
