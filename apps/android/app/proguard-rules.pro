# Kotlin + Coroutines
-keepattributes *Annotation*, Signature, Exceptions, InnerClasses
-dontwarn kotlinx.coroutines.**

# sshj + BouncyCastle
-keep class org.bouncycastle.** { *; }
-keep class net.schmizz.sshj.** { *; }
-keep class com.hierynomus.** { *; }
-dontwarn org.slf4j.**
-dontwarn net.i2p.**

# Kotlinx Serialization
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-keep,includedescriptorclasses class de.schenkei.mobileterminal.**$$serializer { *; }
-keepclassmembers class de.schenkei.mobileterminal.** {
    *** Companion;
}
-keepclasseswithmembers class de.schenkei.mobileterminal.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Compose — default Proguard-Regeln reichen, nur Tooling-Reflection sicher machen
-dontwarn androidx.compose.ui.tooling.**
