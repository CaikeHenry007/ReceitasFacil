# Mantém as classes serializáveis usadas pelo Supabase
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keep,includedescriptorclasses class com.receitasfacil.app.**$$serializer { *; }
-keepclassmembers class com.receitasfacil.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.receitasfacil.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
