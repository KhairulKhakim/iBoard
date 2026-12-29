package com.iboard.emoji

enum class EmojiCategory(val title: String, val icon: String) {
    RECENT("Recent", "🕒"),
    SMILEYS("Smileys", "😀"),
    PEOPLE("People", "👋"),
    ANIMALS("Nature", "🌿"),
    FOOD("Food", "🍔"),
    TRAVEL("Travel", "✈️"),
    ACTIVITIES("Activity", "⚽"),
    OBJECTS("Objects", "💡"),
    SYMBOLS("Symbols", "❤️"),
    FLAGS("Flags", "🇮🇩")
}

data class EmojiEntry(
    val unicode: String,
    val name: String,
    val keywords: List<String>,
    val category: EmojiCategory
)

object EmojiCatalog {

    val allEmojis: List<EmojiEntry> = listOf(
        // Smileys & Emotion
        e("😀", "grinning face", "smile happy senang senyum", EmojiCategory.SMILEYS),
        e("😃", "smiling eyes", "happy joy senang", EmojiCategory.SMILEYS),
        e("😄", "grin", "happy laugh tawa", EmojiCategory.SMILEYS),
        e("😁", "beaming", "smile grin", EmojiCategory.SMILEYS),
        e("😆", "squinting", "laugh haha wkwk", EmojiCategory.SMILEYS),
        e("😅", "sweat smile", "relief nervous lega", EmojiCategory.SMILEYS),
        e("🤣", "rofl", "laugh lol ngakak wkwk", EmojiCategory.SMILEYS),
        e("😂", "joy", "laugh cry haha wkwk", EmojiCategory.SMILEYS),
        e("🙂", "slightly smiling", "ok calm senyum", EmojiCategory.SMILEYS),
        e("🙃", "upside down", "silly", EmojiCategory.SMILEYS),
        e("😉", "wink", "flirt kedip", EmojiCategory.SMILEYS),
        e("😊", "blush", "happy warm senang", EmojiCategory.SMILEYS),
        e("😇", "halo", "angel innocent baik", EmojiCategory.SMILEYS),
        e("🥰", "smiling hearts", "love adore sayang cinta", EmojiCategory.SMILEYS),
        e("😍", "heart eyes", "love crush cinta suka", EmojiCategory.SMILEYS),
        e("🤩", "star struck", "wow excited keren", EmojiCategory.SMILEYS),
        e("😘", "kiss", "love muah cium", EmojiCategory.SMILEYS),
        e("😋", "yum", "delicious enak lapar", EmojiCategory.SMILEYS),
        e("😛", "tongue", "playful", EmojiCategory.SMILEYS),
        e("😜", "winking tongue", "crazy fun", EmojiCategory.SMILEYS),
        e("🤪", "zany", "crazy silly gila", EmojiCategory.SMILEYS),
        e("🤨", "raised eyebrow", "skeptical hmm", EmojiCategory.SMILEYS),
        e("🧐", "monocle", "inspect curious", EmojiCategory.SMILEYS),
        e("🤓", "nerd", "smart geek pintar", EmojiCategory.SMILEYS),
        e("😎", "sunglasses", "cool mantap keren", EmojiCategory.SMILEYS),
        e("🥳", "partying", "celebrate birthday selamat pesta", EmojiCategory.SMILEYS),
        e("😏", "smirk", "sly", EmojiCategory.SMILEYS),
        e("😒", "unamused", "annoyed meh", EmojiCategory.SMILEYS),
        e("😞", "disappointed", "sad kecewa sedih", EmojiCategory.SMILEYS),
        e("😔", "pensive", "sad sorry sedih maaf", EmojiCategory.SMILEYS),
        e("😟", "worried", "anxious khawatir", EmojiCategory.SMILEYS),
        e("😕", "confused", "bingung", EmojiCategory.SMILEYS),
        e("🙁", "frowning", "sad sedih", EmojiCategory.SMILEYS),
        e("😣", "persevering", "struggle", EmojiCategory.SMILEYS),
        e("😢", "cry", "sad tear sedih nangis", EmojiCategory.SMILEYS),
        e("😭", "loudly crying", "sob sad nangis sedih", EmojiCategory.SMILEYS),
        e("😤", "triumph", "angry hmph kesal", EmojiCategory.SMILEYS),
        e("😠", "angry", "mad marah", EmojiCategory.SMILEYS),
        e("😡", "pouting", "furious marah banget", EmojiCategory.SMILEYS),
        e("🤯", "exploding head", "mind blown kaget", EmojiCategory.SMILEYS),
        e("😳", "flushed", "shy embarrassed malu", EmojiCategory.SMILEYS),
        e("🥵", "hot", "sweat panas", EmojiCategory.SMILEYS),
        e("🥶", "cold", "freeze dingin", EmojiCategory.SMILEYS),
        e("😱", "scream", "shocked fear takut kaget", EmojiCategory.SMILEYS),
        e("😨", "fearful", "scared takut", EmojiCategory.SMILEYS),
        e("🤔", "thinking", "hmm pikir", EmojiCategory.SMILEYS),
        e("🤫", "shushing", "quiet ssst diam", EmojiCategory.SMILEYS),
        e("🤭", "hand over mouth", "oops ups", EmojiCategory.SMILEYS),
        e("🫡", "salute", "respect siap", EmojiCategory.SMILEYS),
        e("😴", "sleeping", "sleep tired tidur ngantuk", EmojiCategory.SMILEYS),
        e("🤒", "thermometer", "sick sakit", EmojiCategory.SMILEYS),
        e("🤕", "bandage", "hurt sakit", EmojiCategory.SMILEYS),
        e("🤢", "nauseated", "sick mual", EmojiCategory.SMILEYS),
        e("🤮", "vomiting", "sick muntah", EmojiCategory.SMILEYS),
        e("🤧", "sneezing", "flu bersin", EmojiCategory.SMILEYS),
        e("🫠", "melting", "awkward", EmojiCategory.SMILEYS),
        e("🥹", "holding back tears", "touched terharu", EmojiCategory.SMILEYS),

        // People & Gestures
        e("👋", "wave", "hello bye halo dadah", EmojiCategory.PEOPLE),
        e("🤚", "raised back hand", "stop", EmojiCategory.PEOPLE),
        e("🖐️", "hand fingers", "five", EmojiCategory.PEOPLE),
        e("👌", "ok hand", "okay oke mantap", EmojiCategory.PEOPLE),
        e("🤌", "pinched fingers", "chef", EmojiCategory.PEOPLE),
        e("✌️", "victory", "peace damai", EmojiCategory.PEOPLE),
        e("🤞", "crossed fingers", "luck semoga", EmojiCategory.PEOPLE),
        e("🫰", "finger heart", "love cinta", EmojiCategory.PEOPLE),
        e("🤙", "call me", "hang loose telepon", EmojiCategory.PEOPLE),
        e("👍", "thumbs up", "like good yes bagus oke setuju", EmojiCategory.PEOPLE),
        e("👎", "thumbs down", "dislike bad no jelek", EmojiCategory.PEOPLE),
        e("👊", "fist", "punch bro", EmojiCategory.PEOPLE),
        e("👏", "clap", "applause bravo tepuk tangan", EmojiCategory.PEOPLE),
        e("🙌", "raising hands", "hooray yay", EmojiCategory.PEOPLE),
        e("🫶", "heart hands", "love cinta sayang", EmojiCategory.PEOPLE),
        e("🤝", "handshake", "deal agree sepakat", EmojiCategory.PEOPLE),
        e("🙏", "folded hands", "please thanks sorry tolong makasih maaf", EmojiCategory.PEOPLE),
        e("💪", "flexed biceps", "strong semangat kuat", EmojiCategory.PEOPLE),
        e("👀", "eyes", "look see lihat", EmojiCategory.PEOPLE),
        e("🧠", "brain", "smart pikir otak", EmojiCategory.PEOPLE),

        // Animals & Nature
        e("🐶", "dog", "puppy anjing", EmojiCategory.ANIMALS),
        e("🐱", "cat", "kitty kucing", EmojiCategory.ANIMALS),
        e("🐭", "mouse", "tikus", EmojiCategory.ANIMALS),
        e("🐰", "rabbit", "bunny kelinci", EmojiCategory.ANIMALS),
        e("🐻", "bear", "beruang", EmojiCategory.ANIMALS),
        e("🐼", "panda", "panda", EmojiCategory.ANIMALS),
        e("🦁", "lion", "singa", EmojiCategory.ANIMALS),
        e("🐸", "frog", "kodok", EmojiCategory.ANIMALS),
        e("🦋", "butterfly", "kupu", EmojiCategory.ANIMALS),
        e("🌸", "cherry blossom", "flower bunga", EmojiCategory.ANIMALS),
        e("🌹", "rose", "flower mawar cinta", EmojiCategory.ANIMALS),
        e("🌿", "herb", "leaf daun alam", EmojiCategory.ANIMALS),
        e("☀️", "sun", "sunny morning cerah pagi", EmojiCategory.ANIMALS),
        e("🌙", "crescent moon", "night malam bulan", EmojiCategory.ANIMALS),
        e("⭐", "star", "bintang", EmojiCategory.ANIMALS),
        e("🌈", "rainbow", "pelangi", EmojiCategory.ANIMALS),
        e("🌧️", "rain", "cloud hujan", EmojiCategory.ANIMALS),
        e("⚡", "lightning", "fast petir kilat", EmojiCategory.ANIMALS),
        e("🔥", "fire", "hot lit api keren mantap", EmojiCategory.ANIMALS),

        // Food & Drink
        e("🍔", "burger", "food makan", EmojiCategory.FOOD),
        e("🍕", "pizza", "food makan", EmojiCategory.FOOD),
        e("🍟", "fries", "kentang", EmojiCategory.FOOD),
        e("🍜", "noodles", "mie bakso ramen", EmojiCategory.FOOD),
        e("🍚", "rice", "nasi makan", EmojiCategory.FOOD),
        e("🍗", "poultry leg", "chicken ayam", EmojiCategory.FOOD),
        e("🍣", "sushi", "food", EmojiCategory.FOOD),
        e("🍰", "cake", "birthday kue", EmojiCategory.FOOD),
        e("🍫", "chocolate", "sweet coklat", EmojiCategory.FOOD),
        e("🍎", "apple", "fruit apel", EmojiCategory.FOOD),
        e("🍌", "banana", "pisang", EmojiCategory.FOOD),
        e("🍉", "watermelon", "semangka", EmojiCategory.FOOD),
        e("☕", "coffee", "tea kopi teh pagi", EmojiCategory.FOOD),
        e("🍵", "green tea", "teh", EmojiCategory.FOOD),
        e("🧋", "bubble tea", "boba minum", EmojiCategory.FOOD),
        e("💧", "droplet", "water air", EmojiCategory.FOOD),

        // Travel & Places
        e("🚗", "car", "drive mobil macet", EmojiCategory.TRAVEL),
        e("🏍️", "motorcycle", "motor ojek", EmojiCategory.TRAVEL),
        e("🚆", "train", "kereta", EmojiCategory.TRAVEL),
        e("✈️", "airplane", "flight travel pesawat", EmojiCategory.TRAVEL),
        e("🚀", "rocket", "launch fast roket", EmojiCategory.TRAVEL),
        e("🏠", "house", "home rumah", EmojiCategory.TRAVEL),
        e("🏢", "office", "work kantor", EmojiCategory.TRAVEL),
        e("🏫", "school", "sekolah kampus", EmojiCategory.TRAVEL),
        e("🏥", "hospital", "doctor rumah sakit", EmojiCategory.TRAVEL),
        e("📍", "pin", "location lokasi", EmojiCategory.TRAVEL),

        // Activities
        e("⚽", "soccer", "football bola", EmojiCategory.ACTIVITIES),
        e("🏀", "basketball", "basket", EmojiCategory.ACTIVITIES),
        e("🎮", "video game", "gaming main", EmojiCategory.ACTIVITIES),
        e("🎵", "musical note", "music song lagu musik", EmojiCategory.ACTIVITIES),
        e("🎬", "clapper", "movie film", EmojiCategory.ACTIVITIES),
        e("🎉", "party popper", "celebrate congrats selamat", EmojiCategory.ACTIVITIES),
        e("🎁", "gift", "present hadiah kado", EmojiCategory.ACTIVITIES),
        e("🏆", "trophy", "winner juara", EmojiCategory.ACTIVITIES),

        // Objects
        e("📱", "mobile phone", "hp smartphone telepon", EmojiCategory.OBJECTS),
        e("💻", "laptop", "computer kerja code", EmojiCategory.OBJECTS),
        e("⌨️", "keyboard", "type ketik", EmojiCategory.OBJECTS),
        e("📷", "camera", "photo foto", EmojiCategory.OBJECTS),
        e("💡", "light bulb", "idea ide", EmojiCategory.OBJECTS),
        e("📚", "books", "study learn belajar buku", EmojiCategory.OBJECTS),
        e("📝", "memo", "note write catat", EmojiCategory.OBJECTS),
        e("💰", "money bag", "cash uang bayar", EmojiCategory.OBJECTS),
        e("🔑", "key", "password kunci", EmojiCategory.OBJECTS),
        e("⏰", "alarm clock", "time jam waktu", EmojiCategory.OBJECTS),

        // Symbols
        e("❤️", "red heart", "love cinta sayang", EmojiCategory.SYMBOLS),
        e("🧡", "orange heart", "love", EmojiCategory.SYMBOLS),
        e("💛", "yellow heart", "love", EmojiCategory.SYMBOLS),
        e("💚", "green heart", "love", EmojiCategory.SYMBOLS),
        e("💙", "blue heart", "love", EmojiCategory.SYMBOLS),
        e("💜", "purple heart", "love", EmojiCategory.SYMBOLS),
        e("🖤", "black heart", "love", EmojiCategory.SYMBOLS),
        e("🤍", "white heart", "love", EmojiCategory.SYMBOLS),
        e("💔", "broken heart", "sad patah hati", EmojiCategory.SYMBOLS),
        e("💯", "100", "perfect mantap seratus", EmojiCategory.SYMBOLS),
        e("✅", "check mark", "done yes ok selesai", EmojiCategory.SYMBOLS),
        e("❌", "cross mark", "no wrong batal salah", EmojiCategory.SYMBOLS),
        e("❗", "exclamation", "important penting", EmojiCategory.SYMBOLS),
        e("❓", "question", "what tanya", EmojiCategory.SYMBOLS),
        e("✨", "sparkles", "magic clean baru", EmojiCategory.SYMBOLS),

        // Flags
        e("🇮🇩", "indonesia", "id merah putih jakarta", EmojiCategory.FLAGS),
        e("🇺🇸", "united states", "us usa english", EmojiCategory.FLAGS),
        e("🇬🇧", "united kingdom", "uk english", EmojiCategory.FLAGS),
        e("🇯🇵", "japan", "jepang", EmojiCategory.FLAGS),
        e("🇸🇬", "singapore", "singapura", EmojiCategory.FLAGS),
        e("🇲🇾", "malaysia", "malaysia", EmojiCategory.FLAGS),
        e("🇰🇷", "south korea", "korea", EmojiCategory.FLAGS),
        e("🇦🇺", "australia", "australia", EmojiCategory.FLAGS)
    )

    fun byCategory(category: EmojiCategory): List<EmojiEntry> {
        return allEmojis.filter { it.category == category }
    }

    fun search(query: String): List<EmojiEntry> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return allEmojis
        return allEmojis.filter { entry ->
            entry.name.contains(q) || entry.keywords.any { it.contains(q) }
        }
    }

    private fun e(unicode: String, name: String, keywords: String, category: EmojiCategory) =
        EmojiEntry(unicode, name, keywords.split(" "), category)
}
