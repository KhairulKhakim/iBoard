package com.iboard.suggestion

/**
 * Built-in local-first frequency lexicons and next-word bigrams for English and Indonesian.
 */
object BuiltInDictionaries {

    val englishWords: List<Pair<String, Int>> by lazy {
        val raw = """
            the,1000 be,950 to,940 of,930 and,920 a,910 in,900 that,890 have,880 i,875
            it,870 for,860 not,855 on,850 with,845 he,840 as,835 you,830 do,825 at,820
            this,815 but,810 his,805 by,800 from,795 they,790 we,785 say,780 her,775 she,770
            or,765 an,760 will,755 my,750 one,745 all,740 would,735 there,730 their,725 what,720
            so,715 up,710 out,705 if,700 about,695 who,690 get,685 which,680 go,675 me,670
            when,665 make,660 can,655 like,650 time,645 no,640 just,635 him,630 know,625 take,620
            people,615 into,610 year,605 your,600 good,595 some,590 could,585 them,580 see,575 other,570
            than,565 then,560 now,555 look,550 only,545 come,540 its,535 over,530 think,525 also,520
            back,515 after,510 use,505 two,500 how,495 our,490 work,485 first,480 well,475 way,470
            even,465 new,460 want,455 because,450 any,445 these,440 give,435 day,430 most,425 us,420
            hello,640 hi,630 hey,620 thanks,610 thank,605 please,595 sorry,590 yes,615 okay,600 ok,590
            morning,540 afternoon,490 evening,480 night,530 today,550 tomorrow,520 yesterday,470
            love,560 happy,520 great,550 awesome,510 nice,530 cool,500 amazing,480 best,515 better,500
            home,520 house,490 office,480 school,470 phone,510 message,500 email,495 call,505 text,490
            send,500 sent,480 reply,470 wait,495 soon,485 later,490 right,520 left,475 here,530
            where,515 why,505 need,530 help,525 sure,520 maybe,485 always,490 never,495 really,510
            very,525 much,515 many,500 more,530 less,460 should,510 must,490 might,475 feel,490
            thing,500 things,490 place,480 friend,500 friends,495 family,505 life,510 world,505
            food,480 water,485 coffee,470 lunch,465 dinner,460 breakfast,450 meet,475 meeting,470
            project,465 team,460 code,455 app,470 android,460 keyboard,450 iphone,440 screen,445
            update,460 check,480 confirm,445 done,500 ready,490 finish,460 finished,455 start,480
            open,475 close,465 save,470 delete,460 search,470 find,485 show,480 change,475
            settings,450 theme,440 light,460 dark,455 language,445 english,440 indonesian,430
            don't,520 i'm,540 it's,530 you're,500 can't,495 won't,490 didn't,480 that's,500
            what's,485 we're,475 they're,470 isn't,470 aren't,465 haven't,460 couldn't,455
            because,490 through,470 before,485 between,460 without,465 around,470 during,455
            actually,465 probably,455 definitely,445 especially,435 important,465 problem,470
            question,475 answer,465 idea,460 plan,465 week,485 month,475 minute,460 minutes,465
            hour,460 hours,455 second,460 every,495 each,470 both,470 still,505 already,485
            again,490 away,470 down,485 long,480 little,475 big,475 small,465 high,465 next,490
            last,485 real,465 true,465 false,430 fast,460 slow,440 easy,465 hard,460
            congratulations,420 welcome,465 goodbye,430 bye,460 cheers,430 regards,420
            photo,450 video,455 music,460 game,455 movie,450 book,455 read,470 write,470
            talk,475 chat,470 share,465 watch,465 listen,455 learn,460 understand,465 remember,465
            believe,455 hope,475 wish,460 enjoy,465 thankfulness,380 beautiful,455 wonderful,445
            perfect,465 fine,485 okay,590 alright,460 sounds,455 looks,465 seems,455
            going,510 doing,505 coming,485 working,480 looking,475 trying,470 thinking,465
            getting,475 making,470 taking,465 having,470 being,475 saying,465 telling,455
            asked,460 called,455 needed,450 wanted,460 liked,455 loved,455 tried,455 worked,460
            weather,430 rain,435 sunny,420 traffic,430 drive,445 train,440 flight,435 hotel,430
            price,445 money,460 pay,455 payment,445 order,460 buy,455 shop,440 store,445
            health,440 doctor,430 hospital,425 sleep,465 tired,455 hungry,450 happy,520 sad,440
            angry,430 excited,445 busy,475 free,475 available,455 address,445 number,465 name,490
        """.trimIndent()
        parseWordList(raw)
    }

    val indonesianWords: List<Pair<String, Int>> by lazy {
        val raw = """
            yang,1000 dan,960 di,950 ini,940 itu,930 untuk,920 dengan,910 tidak,905 aku,900
            kamu,895 saya,890 kita,885 kami,880 dia,875 mereka,870 ada,865 bisa,860 sudah,855
            belum,850 akan,845 juga,840 dari,835 ke,830 pada,825 dalam,820 jadi,815 kalau,810
            karena,805 tapi,800 tetapi,795 atau,790 lagi,785 mau,780 harus,775 boleh,770
            apa,765 siapa,760 dimana,755 kapan,750 kenapa,745 mengapa,740 bagaimana,735 gimana,730
            halo,680 hai,670 selamat,665 pagi,660 siang,655 sore,650 malam,645 terima,640 kasih,635
            makasih,630 sama,625 maaf,620 tolong,615 permisi,600 oke,620 siap,615 baik,610
            bagus,605 keren,595 mantap,590 senang,585 sedih,560 cinta,580 sayang,575 rindu,565
            kabar,600 sehat,580 rumah,590 kantor,580 sekolah,570 kampus,555 kerja,585 belajar,575
            makan,590 minum,575 tidur,570 bangun,560 mandi,550 jalan,580 pulang,575 pergi,575
            datang,565 sampai,570 tunggu,565 sebentar,560 sekarang,585 nanti,580 besok,575 kemarin,565
            hari,590 minggu,565 bulan,565 tahun,570 jam,575 menit,560 detik,545 waktu,575
            orang,585 teman,580 keluarga,575 ibu,570 ayah,565 kakak,560 adik,555 anak,565
            banyak,580 sedikit,560 semua,585 beberapa,555 satu,570 dua,565 tiga,555 empat,545 lima,545
            besar,565 kecil,560 panjang,550 pendek,545 baru,575 lama,565 cepat,565 lambat,540
            mudah,555 susah,550 sulit,545 benar,565 salah,560 jelas,555 lengkap,545 penting,565
            pesan,570 telepon,560 nomor,565 alamat,555 nama,580 email,550 aplikasi,550 hp,560
            kirim,565 baca,560 tulis,555 lihat,575 dengar,555 cari,565 buka,565 tutup,555 simpan,555
            hapus,550 ubah,545 pilih,555 mulai,560 selesai,565 lanjut,555 berhenti,545 bantu,560
            bantuan,550 masalah,560 solusi,545 rencana,550 jadwal,550 rapat,540 tugas,555 proyek,545
            uang,560 harga,555 bayar,555 beli,560 jual,545 toko,545 barang,555 paket,550 ongkir,535
            kopi,550 teh,545 nasi,550 goreng,545 ayam,540 air,560 lapar,550 haus,540 kenyang,530
            hujan,545 panas,545 dingin,540 macet,545 mobil,545 motor,545 kereta,535 pesawat,530
            sangat,575 sekali,575 banget,575 terlalu,555 paling,560 lebih,570 kurang,560 cukup,565
            mungkin,565 pasti,565 tentu,555 sebenarnya,550 sepertinya,545 kayaknya,545 ternyata,545
            tetap,560 masih,580 selalu,565 sering,555 kadang,550 jarang,540 pernah,565 tidak,905
            enggak,570 gak,565 nggak,565 udah,570 aja,565 sih,555 dong,550 nih,545 tuh,540
            yuk,550 ayo,555 ya,585 iya,580 bukan,575 jangan,575 mohon,555 silakan,555 harap,545
            selengkapnya,520 informasi,545 berita,540 foto,555 video,550 lagu,545 musik,545 film,540
            bahasa,555 indonesia,560 inggris,545 jakarta,540 bandung,530 surabaya,525 yogyakarta,520
            pengaturan,535 tema,530 gelap,535 terang,535 papan,520 ketik,535 tombol,530 suara,540
            getar,525 kata,565 kalimat,550 huruf,545 angka,545 simbol,535 emoji,535 papan klip,515
            semoga,560 sukses,550 lancar,550 sehat,580 bahagia,555 berkah,535 amin,540
            sampai,570 jumpa,545 dadah,530 hati-hati,540 istirahat,545 semangat,560
        """.trimIndent()
        parseWordList(raw)
    }

    val englishBigrams: Map<String, List<String>> = mapOf(
        "i" to listOf("am", "will", "have"),
        "i'm" to listOf("good", "going", "sorry"),
        "good" to listOf("morning", "night", "luck"),
        "thank" to listOf("you", "god"),
        "thanks" to listOf("for", "a", "so"),
        "how" to listOf("are", "is", "much"),
        "are" to listOf("you", "we", "they"),
        "what" to listOf("is", "are", "time"),
        "see" to listOf("you", "it", "the"),
        "you" to listOf("are", "can", "have"),
        "in" to listOf("the", "a", "my"),
        "on" to listOf("the", "my", "time"),
        "to" to listOf("be", "do", "the"),
        "let" to listOf("me", "us", "know"),
        "no" to listOf("problem", "way", "worries"),
        "have" to listOf("a", "to", "you"),
        "please" to listOf("let", "send", "check"),
        "sorry" to listOf("for", "i", "about"),
        "happy" to listOf("birthday", "to", "new")
    )

    val indonesianBigrams: Map<String, List<String>> = mapOf(
        "terima" to listOf("kasih"),
        "sama" to listOf("sama", "kamu", "aku"),
        "selamat" to listOf("pagi", "siang", "sore"),
        "apa" to listOf("kabar", "itu", "yang"),
        "baik" to listOf("baik", "saja", "sekali"),
        "lagi" to listOf("apa", "dimana", "kerja"),
        "mau" to listOf("makan", "minum", "pergi"),
        "sudah" to listOf("makan", "selesai", "tidur"),
        "belum" to listOf("ada", "tahu", "selesai"),
        "tidak" to listOf("apa", "bisa", "ada"),
        "bisa" to listOf("dibantu", "ketemu", "kirim"),
        "sampai" to listOf("jumpa", "nanti", "besok"),
        "hati" to listOf("hati"),
        "tolong" to listOf("bantu", "kirim", "cek"),
        "mohon" to listOf("maaf", "bantuannya", "tunggu"),
        "aku" to listOf("mau", "lagi", "sudah"),
        "kamu" to listOf("lagi", "sudah", "dimana"),
        "saya" to listOf("akan", "sudah", "ingin")
    )

    val emojiKeywordMap: Map<String, String> = mapOf(
        "love" to "❤️", "cinta" to "❤️", "sayang" to "🥰",
        "happy" to "😊", "senang" to "😊", "bahagia" to "😄",
        "sad" to "😢", "sedih" to "😢",
        "laugh" to "😂", "haha" to "😂", "tertawa" to "😂", "wkwk" to "😂",
        "fire" to "🔥", "api" to "🔥", "keren" to "🔥", "mantap" to "🔥",
        "ok" to "👌", "oke" to "👌", "siap" to "🫡",
        "thanks" to "🙏", "thank" to "🙏", "makasih" to "🙏", "kasih" to "🙏", "maaf" to "🙏",
        "coffee" to "☕", "kopi" to "☕",
        "food" to "🍽️", "makan" to "🍽️",
        "sleep" to "😴", "tidur" to "😴",
        "good" to "👍", "bagus" to "👍", "yes" to "👍",
        "sun" to "☀️", "pagi" to "☀️", "morning" to "☀️",
        "night" to "🌙", "malam" to "🌙",
        "rain" to "🌧️", "hujan" to "🌧️",
        "phone" to "📱", "hp" to "📱",
        "party" to "🎉", "selamat" to "🎉", "congratulations" to "🎉"
    )

    private fun parseWordList(raw: String): List<Pair<String, Int>> {
        return raw.split(Regex("\\s+"))
            .mapNotNull { token ->
                val parts = token.split(",")
                if (parts.size == 2) {
                    val word = parts[0].trim().lowercase()
                    val freq = parts[1].trim().toIntOrNull() ?: 100
                    if (word.isNotEmpty()) word to freq else null
                } else null
            }
            .distinctBy { it.first }
    }
}
