package org.umn.iconic.network

import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.gotrue.Auth
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.serializer.KotlinXSerializer
import kotlinx.serialization.json.Json

object SupabaseNetwork {
    val client = createSupabaseClient(
        supabaseUrl = "https://rbscskxygvsptojkgfzw.supabase.co",
        supabaseKey = "sb_publishable_LrJrxGUWcNt6513bwwa8nA_Mm8C5_4r"
    ) {
        install(Auth)
        install(Postgrest)
        install(Storage)

        // Pengaman format data
        defaultSerializer = KotlinXSerializer(Json {
            ignoreUnknownKeys = true
            isLenient = true
        })
    }
}