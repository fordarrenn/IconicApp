package org.umn.iconic.data

import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.gotrue.Auth
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage

object SupabaseNetwork {
    val client = createSupabaseClient(
        supabaseUrl = "URL_SUPABASE_KAMU",
        supabaseKey = "ANON_KEY_KAMU"
    ) {
        install(Auth)
        install(Postgrest)
        install(Realtime)
        install(Storage)
    }
}