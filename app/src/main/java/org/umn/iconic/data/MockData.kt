package org.umn.iconic.data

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
    val x: Float,
    val y: Float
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
    val name: String,
    val age: Int,
    val badge: String,
    val distance: String,
    val location: String,
    val title: String,
    val slotsRemaining: String,
    val tags: List<String>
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

    // Used for the mock map canvas
    val mapPins = listOf(
        MapPin(
            "kantin_c",
            "KANTIN GEDUNG C",
            "Area Meja #14",
            0.30f,
            0.35f
        ),
        MapPin(
            "lab_ti",
            "LAB TEKNIK INFORMATIKA",
            "Studio Coding & Software",
            0.55f,
            0.65f
        ),
        MapPin(
            "gor",
            "GOR KAMPUS",
            "Slot tersedia",
            0.78f,
            0.30f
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

    val flashCard = FlashCard(
        name = "Valery",
        age = 21,
        badge = "TI '24",
        distance = "~350m",
        location = "Area Kantin C (GPS hidden)",
        title = "Looking for a Valorant duo 🎮",
        slotsRemaining = "1 Slot Remaining",
        tags = listOf("#LFG Competitive", "#LFG", "#MejaColokan")
    )

    val flashFilters = listOf("All Campus", "Radius <500m", "Radius 1km")

    // PROFILING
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

    // CAT MOCK
    val chatCategories = listOf("All (4)", "⚡ Flash Match/Online (2)", "Request (1)")

    // QUICK REPLY MOCK
    val quickReplies = listOf(
        "Otw ke sana ya! 🏃",
        "Boleh titip kue americano? ☕"
    )
}