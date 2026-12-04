# --- kotlinx.serialization ---
-keepattributes *Annotation*, InnerClasses, Signature, Exceptions, EnclosingMethod
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.inventtrack.**$$serializer { *; }
-keepclassmembers class com.inventtrack.** { *** Companion; }
-keepclasseswithmembers class com.inventtrack.** { kotlinx.serialization.KSerializer serializer(...); }
# DTOs: sus nombres de campo se mapean a columnas de la base de datos.
-keep class com.inventtrack.data.remote.dto.** { *; }

# --- Ktor ---
-keep class io.ktor.client.engine.okhttp.OkHttpEngineContainer { *; }
-keep class io.ktor.serialization.kotlinx.json.KotlinxSerializationJsonExtensionProvider { *; }
-dontwarn io.ktor.**
-dontwarn org.slf4j.**
-dontwarn java.lang.management.**

# --- supabase-kt ---
-keep class io.github.jan.supabase.** { *; }
-dontwarn io.github.jan.supabase.**

# --- OkHttp ---
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
