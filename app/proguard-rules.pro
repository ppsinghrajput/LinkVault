# Jsoup
-keeppackagenames org.jsoup.nodes
# Kotlinx serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class com.linkvault.ai.** {
    *** Companion;
}
-keepclasseswithmembers class com.linkvault.ai.** {
    kotlinx.serialization.KSerializer serializer(...);
}
