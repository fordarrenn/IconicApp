package org.umn.iconic.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "user_profiles")
data class UserProfile(
    @PrimaryKey val id: String,
    @SerialName("full_name") val name: String = "",
    @SerialName("student_id") val studentId: String? = null,
    val phone: String? = null,
    val email: String = "",
    val major: String = "",
    val age: Int? = null,
    @SerialName("photo_url") val photoUrl: String? = null,
    @SerialName("last_latitude") val lastLatitude: Double? = null,
    @SerialName("last_longitude") val lastLongitude: Double? = null,
    @SerialName("hangouts_joined") val hangoutsJoined: Int = 0,
    @SerialName("flash_matches") val flashMatches: Int = 0,
    @SerialName("trust_score") val trustScore: Int = 100,
    @SerialName("is_online") val isOnline: Boolean = false
)
