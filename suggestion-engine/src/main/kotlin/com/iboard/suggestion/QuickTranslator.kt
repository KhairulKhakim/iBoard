package com.iboard.suggestion

/**
 * Offline bidirectional English <-> Indonesian phrase and word translator
 * for the keyboard toolbar's quick translate helper.
 */
object QuickTranslator {

    private val enToId = mapOf(
        "hello" to "halo",
        "hi" to "hai",
        "good morning" to "selamat pagi",
        "good afternoon" to "selamat siang",
        "good evening" to "selamat sore",
        "good night" to "selamat malam",
        "how are you" to "apa kabar",
        "i am fine" to "saya baik-baik saja",
        "thank you" to "terima kasih",
        "thanks" to "makasih",
        "you are welcome" to "sama-sama",
        "sorry" to "maaf",
        "excuse me" to "permisi",
        "please" to "tolong",
        "yes" to "iya",
        "no" to "tidak",
        "maybe" to "mungkin",
        "ok" to "oke",
        "okay" to "oke",
        "where are you" to "kamu dimana",
        "what are you doing" to "lagi ngapain",
        "i love you" to "aku cinta kamu",
        "see you later" to "sampai jumpa nanti",
        "see you tomorrow" to "sampai jumpa besok",
        "happy birthday" to "selamat ulang tahun",
        "congratulations" to "selamat",
        "wait a minute" to "tunggu sebentar",
        "on my way" to "sedang di jalan",
        "i don't know" to "saya tidak tahu",
        "no problem" to "tidak masalah",
        "good luck" to "semoga berhasil",
        "eat" to "makan",
        "drink" to "minum",
        "sleep" to "tidur",
        "work" to "kerja",
        "home" to "rumah",
        "office" to "kantor",
        "friend" to "teman",
        "family" to "keluarga",
        "money" to "uang",
        "today" to "hari ini",
        "tomorrow" to "besok",
        "yesterday" to "kemarin",
        "help" to "bantuan",
        "water" to "air",
        "coffee" to "kopi"
    )

    private val idToEn: Map<String, String> = enToId.entries.associate { (k, v) -> v to k } + mapOf(
        "makasih" to "thanks",
        "tidak apa apa" to "it's okay",
        "tidak apa-apa" to "it's okay",
        "saya" to "I",
        "aku" to "I",
        "kamu" to "you",
        "kita" to "we",
        "kami" to "we",
        "mereka" to "they",
        "sudah" to "already",
        "belum" to "not yet",
        "sekarang" to "now",
        "nanti" to "later",
        "bagus" to "good",
        "keren" to "cool",
        "mantap" to "awesome",
        "senang" to "happy",
        "sedih" to "sad",
        "cinta" to "love",
        "lapar" to "hungry",
        "haus" to "thirsty"
    )

    fun translate(input: String, fromLang: String, toLang: String): String? {
        val normalized = input.trim().lowercase()
        if (normalized.isEmpty()) return null

        val direct = when {
            fromLang == "en" && toLang == "id" -> enToId[normalized]
            fromLang == "id" && toLang == "en" -> idToEn[normalized]
            else -> enToId[normalized] ?: idToEn[normalized]
        }
        if (direct != null) return direct

        // Word-by-word best-effort translation for short phrases
        val dict = if (fromLang == "id") idToEn else enToId
        val tokens = normalized.split(Regex("\\s+"))
        var matchedAny = false
        val translatedTokens = tokens.map { token ->
            val hit = dict[token]
            if (hit != null) {
                matchedAny = true
                hit
            } else {
                token
            }
        }
        return if (matchedAny) translatedTokens.joinToString(" ") else null
    }
}
