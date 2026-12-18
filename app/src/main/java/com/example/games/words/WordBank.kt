package com.example.games.words

enum class WordCategory(val label: String) {
    ALL("Semua"),
    HEWAN("Hewan"),
    TEKNOLOGI("Teknologi"),
    NEGARA("Negara"),
    MAKANAN("Makanan"),
    ALAM("Alam")
}

data class WordEntry(
    val word: String,
    val hint: String,
    val category: WordCategory
)

object WordBank {
    val entries: List<WordEntry> = listOf(
        // Hewan
        WordEntry("KOMODO", "Kadal raksasa endemik dari Indonesia", WordCategory.HEWAN),
        WordEntry("HARIMAU", "Kucing besar bercorak loreng", WordCategory.HEWAN),
        WordEntry("LUMBA", "Mamalia laut cerdas yang suka melompat", WordCategory.HEWAN),
        WordEntry("CENDRAWASIH", "Burung surga berbulu indah dari Papua", WordCategory.HEWAN),
        WordEntry("BUNGLON", "Reptil yang bisa mengubah warna kulit", WordCategory.HEWAN),
        WordEntry("JERAPAH", "Hewan darat berleher paling panjang", WordCategory.HEWAN),
        WordEntry("PINGUIN", "Burung yang pandai berenang di kutub", WordCategory.HEWAN),
        WordEntry("GAJAH", "Mamalia darat terbesar dengan belalai", WordCategory.HEWAN),
        WordEntry("ORANGUTAN", "Kera besar cerdas penghuni hutan Kalimantan", WordCategory.HEWAN),
        WordEntry("KELELAWAR", "Satu-satunya mamalia yang dapat terbang", WordCategory.HEWAN),

        // Teknologi
        WordEntry("ALGORITMA", "Langkah terstruktur untuk memecahkan masalah", WordCategory.TEKNOLOGI),
        WordEntry("ANDROID", "Sistem operasi ponsel berikon robot hijau", WordCategory.TEKNOLOGI),
        WordEntry("SATELIT", "Benda buatan yang mengorbit bumi", WordCategory.TEKNOLOGI),
        WordEntry("KOTLIN", "Bahasa pemrograman modern untuk aplikasi Android", WordCategory.TEKNOLOGI),
        WordEntry("KEYBOARD", "Papan ketik untuk memasukkan huruf", WordCategory.TEKNOLOGI),
        WordEntry("INTERNET", "Jaringan komputer global saling terhubung", WordCategory.TEKNOLOGI),
        WordEntry("PROSESOR", "Otak utama yang menjalankan perintah komputer", WordCategory.TEKNOLOGI),
        WordEntry("ROBOTIKA", "Cabang ilmu merancang mesin otomatis", WordCategory.TEKNOLOGI),
        WordEntry("BATERAI", "Penyimpan daya listrik pada perangkat portabel", WordCategory.TEKNOLOGI),
        WordEntry("KAMERA", "Perangkat untuk menangkap foto dan video", WordCategory.TEKNOLOGI),

        // Negara
        WordEntry("INDONESIA", "Negara kepulauan terbesar di Asia Tenggara", WordCategory.NEGARA),
        WordEntry("JEPANG", "Negeri matahari terbit dengan bunga sakura", WordCategory.NEGARA),
        WordEntry("BRASIL", "Negara Amerika Selatan terkenal dengan sepak bola", WordCategory.NEGARA),
        WordEntry("MESIR", "Negara asal piramida dan Sungai Nil", WordCategory.NEGARA),
        WordEntry("KANADA", "Negara berbendera daun maple di Amerika Utara", WordCategory.NEGARA),
        WordEntry("ITALIA", "Negara berbentuk sepatu bot asal pizza", WordCategory.NEGARA),
        WordEntry("AUSTRALIA", "Benua sekaligus negara habitat kanguru", WordCategory.NEGARA),
        WordEntry("NORWEGIA", "Negara Skandinavia terkenal dengan fjord", WordCategory.NEGARA),
        WordEntry("KOREA", "Negeri ginseng di Asia Timur", WordCategory.NEGARA),
        WordEntry("MAROKO", "Negara Afrika Utara dengan kota biru Chefchaouen", WordCategory.NEGARA),

        // Makanan
        WordEntry("RENDANG", "Masakan daging kaya rempah dari Minangkabau", WordCategory.MAKANAN),
        WordEntry("MARTABAK", "Kue manis atau gurih populer di malam hari", WordCategory.MAKANAN),
        WordEntry("LONTONG", "Olahan beras padat dibungkus daun pisang", WordCategory.MAKANAN),
        WordEntry("BAKSO", "Bola daging kenyal disajikan dengan kuah hangat", WordCategory.MAKANAN),
        WordEntry("KETUPAT", "Olahan beras dalam anyaman janur berbentuk ketupat", WordCategory.MAKANAN),
        WordEntry("GUDEG", "Masakan nangka muda manis khas Yogyakarta", WordCategory.MAKANAN),
        WordEntry("PEMPEK", "Olahan ikan khas Palembang dengan kuah cuko", WordCategory.MAKANAN),
        WordEntry("RAWON", "Sup daging berkuah hitam dari kluwek", WordCategory.MAKANAN),
        WordEntry("SERABI", "Kue tradisional panggang berbahan tepung beras dan santan", WordCategory.MAKANAN),
        WordEntry("KERUPUK", "Camilan renyah pendamping berbagai hidangan", WordCategory.MAKANAN),

        // Alam
        WordEntry("GUNUNG", "Dataran tinggi menjulang jauh di atas permukaan", WordCategory.ALAM),
        WordEntry("SAMUDRA", "Lautan luas yang memisahkan antar benua", WordCategory.ALAM),
        WordEntry("PELANGI", "Lengkungan warna-warni muncul setelah hujan", WordCategory.ALAM),
        WordEntry("GERHANA", "Peristiwa tertutupnya cahaya matahari atau bulan", WordCategory.ALAM),
        WordEntry("GALAKSI", "Kumpulan miliaran bintang dan nebula di angkasa", WordCategory.ALAM),
        WordEntry("AURORA", "Cahaya menari alami di langit kutub malam", WordCategory.ALAM),
        WordEntry("GLETSER", "Bongkahan es raksasa bergerak perlahan di pegunungan", WordCategory.ALAM),
        WordEntry("KRAKATAU", "Gunung api terkenal di Selat Sunda", WordCategory.ALAM),
        WordEntry("METEOR", "Batuan angkasa yang terbakar di atmosfer", WordCategory.ALAM),
        WordEntry("SAVANA", "Padang rumput luas dengan pepohonan jarang", WordCategory.ALAM)
    )

    fun pickRandom(category: WordCategory, excluding: String? = null): WordEntry {
        val pool = if (category == WordCategory.ALL) entries else entries.filter { it.category == category }
        val filtered = pool.filter { it.word != excluding }
        return (filtered.ifEmpty { pool }).random()
    }
}
