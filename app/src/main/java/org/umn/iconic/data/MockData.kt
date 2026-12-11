package org.umn.iconic.data

import androidx.annotation.DrawableRes
import androidx.compose.ui.Alignment
import com.google.android.gms.maps.model.LatLng
import org.umn.iconic.R

// FOR TESTING PURPOSES ONLY, WILL BE DEACTIVATED LATER
data class ChatPreview(
    val name: String,
    val time: String,
    val badge: String,
    val tag: String,
    val message: String
)

data class FlashMatch(
    val name: String,
    val distance: String
)

data class MapPin(
    val id: String,
    val label: String,
    val subLabel: String,
    val position: LatLng
)

data class ChatMessage(
    val id: String,
    val author: String,
    val text: String,
    val time: String,
    val isIcebreaker: Boolean = false,
    val seen: Boolean = false
)

data class FlashCard(
    val id: String = "",
    val userId: String,
    val name: String,
    val age: Int,
    val badge: String,
    val distance: String,
    val location: String,
    val title: String,
    val slotsRemaining: String,
    val maxSlots: Int = 1,
    val currentSlots: Int = 0,
    val tags: List<String>,
    @DrawableRes val imageRes: Int? = null,
    val imageAlignment: Alignment = Alignment.TopCenter,
    val imageUrl: String? = null
)

data class ProfileStats(
    val hangoutsJoined: Int,
    val flashMatches: Int,
    val trustScore: Int
)

data class ProfileInfo(
    val name: String,
    val age: Int,
    val major: String,
    val email: String,
    val badges: List<String>
)

object MockData {
    val flashMatches = listOf(
        FlashMatch("Valery", "425m"),
        FlashMatch("Wilbert", "1.1km"),
        FlashMatch("Darren", "25m"),
        FlashMatch("Cally", "55m"),
    )

    val chats = listOf(
        ChatPreview(
            "Valery",
            "10:43 WIB",
            "TI '22",
            "📌 Kantin B • Sisa 42 min",
            "Gas, ke sini aja kak! Hujannya emas..."
        ),
        ChatPreview(
            "Wilbert",
            "09:30 WIB",
            "FEB '23",
            "📌 GOR Kampus (Slot Tersedia)",
            "Kamu biasa main di lapangan berapa?"
        ),
        ChatPreview(
            "Cally",
            "Kemarin",
            "FBKD '24",
            "📌 Caffe Darlong (Ping 4m)",
            "Gas login Discord, id kamu apa?"
        ),
        ChatPreview(
            "Darren",
            "Kemarin",
            "Kedokteran '23",
            "📌 Perpus Pusat Lt. 2",
            "Boleh kirim link catatannya dulu?"),
    )


    val mapPins = listOf(
        MapPin(
            "kantin_c",
            "KANTIN GEDUNG C",
            "Area Meja #14",
            LatLng(-6.2580, 106.6190)
        ),
        MapPin(
            "lab_ti",
            "LAB TEKNIK INFORMATIKA",
            "Studio Coding & Software",
            LatLng(-6.2575, 106.6185)
        ),
        MapPin(
            "gor",
            "GOR KAMPUS",
            "Slot tersedia",
            LatLng(-6.2580, 106.6190)
        )
    )
    private val messageMap: Map<String, List<ChatMessage>> = mapOf(
        "Valery" to listOf(
            ChatMessage(
                id = "m1",
                author = "Valery",
                text = "Lagi di meja pojok deket colokan Kantin C, mau titip jus atau langsung gabung meja?",
                time = "12:40 WIB",
                isIcebreaker = true
            ),
            ChatMessage(
                id = "m2",
                author = "me",
                text = "Halo Val! Boleh gabung ya, aku bawa kopi 2 nih, biar enak",
                time = "12:42 WIB",
                seen = true
            ),
            ChatMessage(
                id = "m3",
                author = "Valery",
                text = "GASSS! Langsung ke sini aja kak, meja aman ada 2 colokan nganggur hehe",
                time = "12:43 WIB"
            ),
        ),
        "Wilbert" to listOf(
            ChatMessage(
                id = "w1",
                author = "Wilbert",
                text = "Kamu biasa main di lapangan berapa? Kita atur jadwalnya.",
                time = "09:20 WIB",
                isIcebreaker = true
            ),
        ),
        "Cally" to listOf(
            ChatMessage(
                id = "c1",
                author = "Cally",
                text = "Gas login Discord bro, id kamu apa?",
                time = "Kemarin",
                isIcebreaker = true
            ),
        ),
        "Darren" to listOf(
            ChatMessage(
                id = "d1",
                author = "Darren",
                text = "Boleh kirim link catatannya dulu?",
                time = "Kemarin",
                isIcebreaker = true
            ),
        ),
    )
    fun messagesFor(userName: String): List<ChatMessage> = messageMap[userName] ?: emptyList()


    val flashCards = listOf(
        FlashCard(
            userId = "9c607879-c6ad-44d9-926d-4359c1d95140",
            name = "Valery",
            age = 21,
            badge = "TI '24",
            distance = "~350m",
            location = "Area Kantin C (GPS hidden)",
            title = "Looking for a Valorant duo 🎮",
            slotsRemaining = "1 Slot Remaining",
            tags = listOf("#LFG Competitive", "#LFG", "#MejaColokan"),
            imageRes = R.drawable.valery
        ),
        FlashCard(
            userId = "22222222-2222-2222-2222-222222222222", // <-- GANTI dengan UUID Akun HP Kedua
            name = "Jessica",
            age = 21,
            badge = "TI '23",
            distance = "~150m",
            location = "Kantin C (Meja #2)",
            title = "Nugas Mobile App & ngopi santai ☕💻",
            slotsRemaining = "1 Slot Left",
            tags = listOf("#Android", "#Kotlin", "#Nugas"),
            imageRes = R.drawable.jessica
        ),
        FlashCard(
            userId = "33333333-3333-3333-3333-333333333333", // <-- Bebas mau diisi apa (buat tes)
            name = "Marko",
            age = 20,
            badge = "SI '23",
            distance = "~300m",
            location = "Lapangan Basket UMN",
            title = "Kurang 1 orang buat sparingan basket jam 4! 🏀",
            slotsRemaining = "1 Slot Left",
            tags = listOf("#Sports", "#Basketball", "#UMN"),
            imageRes = R.drawable.marko,
            imageAlignment = Alignment.TopCenter
        ),
        FlashCard(
            userId = "44444444-4444-4444-4444-444444444444", // <-- Bebas mau diisi apa (buat tes)
            name = "Siti",
            age = 19,
            badge = "DKV '24",
            distance = "~500m",
            location = "Perpustakaan Lt. 2",
            title = "Cari temen ngobrol & diskusi UI/UX Design 🎨",
            slotsRemaining = "2 Slots Left",
            tags = listOf("#Figma", "#UIUX", "#Design"),
            imageRes = R.drawable.siti
        )
    )

    val flashCard = flashCards.first()

    val flashFilters = listOf("All Campus", "Radius <500m", "Radius 1km")


    val profile = ProfileInfo(
        name = "Jocellyn",
        age = 21,
        major = "Teknik Informatika '24",
        email = "jocellyn@umn.ac.id",
        badges = listOf("✓ Verified Student", "@umn.ac.id")
    )

    val profileStats = ProfileStats(
        hangoutsJoined = 12,
        flashMatches = 28,
        trustScore = 98
    )


    val chatCategories = listOf("All (4)", "⚡ Flash Match/Online (2)", "Request (1)")


    val quickReplies = listOf(
        "Otw ke sana ya! 🏃",
        "Boleh titip kue americano? ☕"
    )
}