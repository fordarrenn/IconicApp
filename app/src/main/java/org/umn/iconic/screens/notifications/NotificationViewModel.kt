package org.umn.iconic.screens.notifications

// super all in one notif push

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.decodeRecord
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.umn.iconic.data.AppNotification
import org.umn.iconic.network.SupabaseNetwork
import kotlin.time.Duration.Companion.milliseconds

class NotificationViewModel : ViewModel() {
    private val supabase = SupabaseNetwork.client
    private var realtimeChannel: RealtimeChannel? = null

    var notifications by mutableStateOf<List<AppNotification>>(emptyList())
        private set
    var isLoading by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set

    private val currentUserId: String?
        get() = supabase.auth.currentUserOrNull()?.id

    init {
        loadNotifications()
        listenForNotifications()
        startRefreshFallback()
    }

    fun loadNotifications() {
        val userId = currentUserId ?: run {
            notifications = emptyList()
            errorMessage = "Please login to check notification!"
            return
        }
        viewModelScope.launch {
            isLoading = notifications.isEmpty()
            try {
                val result = supabase.postgrest["notifications"].select {
                    filter {
                        eq("recipient_id", userId)
                        eq("is_deleted", false)
                        eq("is_read", false)
                    }
                    order("created_at", Order.DESCENDING)
                }
                notifications = result.decodeList<AppNotification>()
                errorMessage = null
            } catch (e: Exception) {
                errorMessage = e.localizedMessage ?: "Failed to load notifications!"
            } finally {
                isLoading = false
            }
        }
    }

    fun markAsRead(notification: AppNotification) {
        if (notification.isRead) return
        viewModelScope.launch {
            try {
                supabase.postgrest["notifications"].update(
                    { set("is_read", true) }
                ) {
                    filter { eq("id", notification.id); eq("recipient_id", currentUserId ?: "") }
                }
                // Open notif
                notifications = notifications.filterNot { it.id == notification.id }
            } catch (e: Exception) {
                errorMessage = e.localizedMessage ?: "Failed to update notifications!"
            }
        }
    }

    fun deleteNotification(notification: AppNotification) {
        viewModelScope.launch {
            try {
                supabase.postgrest["notifications"].update(
                    { set("is_deleted", true) }
                ) {
                    filter { eq("id", notification.id); eq("recipient_id", currentUserId ?: "") }
                }
                notifications = notifications.filterNot { it.id == notification.id }
            } catch (e: Exception) {
                errorMessage = e.localizedMessage ?: "Failed to delete notification!"
            }
        }
    }

    private fun listenForNotifications() {
        val userId = currentUserId ?: return
        val channel = supabase.channel("notifications_$userId")
        realtimeChannel = channel
        val changes = channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
            table = "notifications"
            filter("recipient_id", io.github.jan.supabase.postgrest.query.filter.FilterOperator.EQ, userId)
        }
        viewModelScope.launch {
            changes.collect { action ->
                val incoming = action.decodeRecord<AppNotification>()
                if (!incoming.isDeleted && notifications.none { it.id == incoming.id }) {
                    notifications = listOf(incoming) + notifications
                }
            }
        }
        viewModelScope.launch {
            try { channel.subscribe(blockUntilSubscribed = true) }
            catch (e: Exception) { errorMessage = "Not Connected Realtime!" }
        }
    }

    private fun startRefreshFallback() {
        viewModelScope.launch {
            while (isActive) {
                delay(15000.milliseconds)
                loadNotifications()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        realtimeChannel?.let { channel ->
            viewModelScope.launch { supabase.realtime.removeChannel(channel) }
        }
    }
}
