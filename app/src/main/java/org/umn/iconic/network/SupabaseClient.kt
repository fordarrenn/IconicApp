package org.umn.iconic.network

import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.gotrue.Auth
import io.github.jan.supabase.gotrue.SettingsSessionManager // <-- TAMBAHAN IMPORT
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.serializer.KotlinXSerializer
import io.github.jan.supabase.storage.Storage
import kotlinx.serialization.json.Json

object SupabaseNetwork {
    val client = createSupabaseClient(
        supabaseUrl = "https://rbscskxygvsptojkgfzw.supabase.co",
        supabaseKey = "sb_publishable_LrJrxGUWcNt6513bwwa8nA_Mm8C5_4r"
    ) {
        install(Auth) {
            // INI KUNCINYA AGAR AUTO-LOGIN BERJALAN
            sessionManager = SettingsSessionManager()
        }
        install(Postgrest)
        install(Realtime)
        install(Storage)

        defaultSerializer = KotlinXSerializer(Json {
            ignoreUnknownKeys = true
            isLenient = true
        })
    }
}