package org.umn.iconic.network

import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.gotrue.Auth
import io.github.jan.supabase.postgrest.Postgrest

object SupabaseNetwork {
    val client = createSupabaseClient(
        supabaseUrl = "https://rbscskxygvsptojkgfzw.supabase.co",
        supabaseKey = "sb_publishable_LrJrxGUWcNt6513bwwa8nA_Mm8C5_4r"
    ) {
        install(Auth)
        install(Postgrest)
    }
}