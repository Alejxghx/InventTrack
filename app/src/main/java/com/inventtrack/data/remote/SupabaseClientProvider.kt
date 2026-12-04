package com.inventtrack.data.remote

import com.inventtrack.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.serializer.KotlinXSerializer
import kotlinx.serialization.json.Json

/**
 * Único cliente de Supabase de la app. Usa solo la clave anon (pública): la seguridad
 * la ponen las políticas RLS. La sesión se guarda y restaura sola (SessionManager de Auth).
 */
object SupabaseClientProvider {

    internal val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val client: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseKey = BuildConfig.SUPABASE_ANON_KEY
        ) {
            defaultSerializer = KotlinXSerializer(json)
            install(Auth)
            install(Postgrest)
            install(Realtime)
            install(Functions)
        }
    }
}
