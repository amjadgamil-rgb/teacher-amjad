package com.example.domain.model

data class QuranSurah(
    val number: Int,
    val name: String,
    val totalAyahs: Int,
    val juz: Int = 1,
    val englishName: String = ""
)

object QuranData {
    val surahs: List<QuranSurah> = listOf(
        QuranSurah(1, "الفاتحة", 7, 1, "Al-Fatihah"),
        QuranSurah(2, "البقرة", 286, 1, "Al-Baqarah"),
        QuranSurah(3, "آل عمران", 200, 3, "Ali 'Imran"),
        QuranSurah(4, "النساء", 176, 4, "An-Nisa"),
        QuranSurah(5, "المائدة", 120, 6, "Al-Ma'idah"),
        QuranSurah(6, "الأنعام", 165, 7, "Al-An'am"),
        QuranSurah(7, "الأعراف", 206, 8, "Al-A'raf"),
        QuranSurah(8, "الأنفال", 75, 9, "Al-Anfal"),
        QuranSurah(9, "التوبة", 129, 10, "At-Tawbah"),
        QuranSurah(10, "يونس", 109, 11, "Yunus"),
        QuranSurah(11, "هود", 123, 11, "Hud"),
        QuranSurah(12, "يوسف", 111, 12, "Yusuf"),
        QuranSurah(13, "الرعد", 43, 13, "Ar-Ra'd"),
        QuranSurah(14, "إبراهيم", 52, 13, "Ibrahim"),
        QuranSurah(15, "الحجر", 99, 14, "Al-Hijr"),
        QuranSurah(16, "النحل", 128, 14, "An-Nahl"),
        QuranSurah(17, "الإسراء", 111, 15, "Al-Isra"),
        QuranSurah(18, "الكهف", 110, 15, "Al-Kahf"),
        QuranSurah(19, "مريم", 98, 16, "Maryam"),
        QuranSurah(20, "طه", 135, 16, "Ta-Ha"),
        QuranSurah(21, "الأنبياء", 112, 17, "Al-Anbiya"),
        QuranSurah(22, "الحج", 78, 17, "Al-Hajj"),
        QuranSurah(23, "المؤمنون", 118, 18, "Al-Mu'minun"),
        QuranSurah(24, "النور", 64, 18, "An-Nur"),
        QuranSurah(25, "الفرقان", 77, 18, "Al-Furqan"),
        QuranSurah(26, "الشعراء", 227, 19, "Ash-Shu'ara"),
        QuranSurah(27, "النمل", 93, 19, "An-Naml"),
        QuranSurah(28, "القصص", 88, 20, "Al-Qasas"),
        QuranSurah(29, "العنكبوت", 69, 20, "Al-'Ankabut"),
        QuranSurah(30, "الروم", 60, 21, "Ar-Rum"),
        QuranSurah(31, "لقمان", 34, 21, "Luqman"),
        QuranSurah(32, "السجدة", 30, 21, "As-Sajdah"),
        QuranSurah(33, "الأحزاب", 73, 21, "Al-Ahzab"),
        QuranSurah(34, "سبأ", 54, 22, "Saba"),
        QuranSurah(35, "فاطر", 45, 22, "Fatir"),
        QuranSurah(36, "يس", 83, 22, "Ya-Sin"),
        QuranSurah(37, "الصافات", 182, 23, "As-Saffat"),
        QuranSurah(38, "ص", 88, 23, "Sad"),
        QuranSurah(39, "الزمر", 75, 23, "Az-Zumar"),
        QuranSurah(40, "غافر", 85, 24, "Ghafir"),
        QuranSurah(41, "فصلت", 54, 24, "Fussilat"),
        QuranSurah(42, "الشورى", 53, 25, "Ash-Shura"),
        QuranSurah(43, "الزخرف", 89, 25, "Az-Zukhruf"),
        QuranSurah(44, "الدخان", 59, 25, "Ad-Dukhan"),
        QuranSurah(45, "الجاثية", 37, 25, "Al-Jathiyah"),
        QuranSurah(46, "الأحقاف", 35, 26, "Al-Ahqaf"),
        QuranSurah(47, "محمد", 38, 26, "Muhammad"),
        QuranSurah(48, "الفتح", 29, 26, "Al-Fath"),
        QuranSurah(49, "الحجرات", 18, 26, "Al-Hujurat"),
        QuranSurah(50, "ق", 45, 26, "Qaf"),
        QuranSurah(51, "الذاريات", 60, 26, "Adh-Dhariyat"),
        QuranSurah(52, "الطور", 49, 27, "At-Tur"),
        QuranSurah(53, "النجم", 62, 27, "An-Najm"),
        QuranSurah(54, "القمر", 55, 27, "Al-Qamar"),
        QuranSurah(55, "الرحمن", 78, 27, "Ar-Rahman"),
        QuranSurah(56, "الواقعة", 96, 27, "Al-Waqi'ah"),
        QuranSurah(57, "الحديد", 29, 27, "Al-Hadid"),
        QuranSurah(58, "المجادلة", 22, 28, "Al-Mujadila"),
        QuranSurah(59, "الحشر", 24, 28, "Al-Hashr"),
        QuranSurah(60, "الممتحنة", 13, 28, "Al-Mumtahanah"),
        QuranSurah(61, "الصف", 14, 28, "As-Saff"),
        QuranSurah(62, "الجمعة", 11, 28, "Al-Jumu'ah"),
        QuranSurah(63, "المنافقون", 11, 28, "Al-Munafiqun"),
        QuranSurah(64, "التغابن", 18, 28, "At-Taghabun"),
        QuranSurah(65, "الطلاق", 12, 28, "At-Talaq"),
        QuranSurah(66, "التحريم", 12, 28, "At-Tahrim"),
        QuranSurah(67, "الملك", 30, 29, "Al-Mulk"),
        QuranSurah(68, "القلم", 52, 29, "Al-Qalam"),
        QuranSurah(69, "الحاقة", 52, 29, "Al-Haqqah"),
        QuranSurah(70, "المعارج", 44, 29, "Al-Ma'arij"),
        QuranSurah(71, "نوح", 28, 29, "Nuh"),
        QuranSurah(72, "الجن", 28, 29, "Al-Jinn"),
        QuranSurah(73, "المزمل", 20, 29, "Al-Muzzammil"),
        QuranSurah(74, "المدثر", 56, 29, "Al-Muddaththir"),
        QuranSurah(75, "القيامة", 40, 29, "Al-Qiyamah"),
        QuranSurah(76, "الإنسان", 31, 29, "Al-Insan"),
        QuranSurah(77, "المرسلات", 50, 29, "Al-Mursalat"),
        QuranSurah(78, "النبأ", 40, 30, "An-Naba"),
        QuranSurah(79, "النازعات", 46, 30, "An-Nazi'at"),
        QuranSurah(80, "عبس", 42, 30, "'Abasa"),
        QuranSurah(81, "التكوير", 29, 30, "At-Takwir"),
        QuranSurah(82, "الانفطار", 19, 30, "Al-Infitar"),
        QuranSurah(83, "المطففين", 36, 30, "Al-Mutaffifin"),
        QuranSurah(84, "الانشقاق", 25, 30, "Al-Inshiqaq"),
        QuranSurah(85, "البروج", 22, 30, "Al-Buruj"),
        QuranSurah(86, "الطارق", 17, 30, "At-Tariq"),
        QuranSurah(87, "الأعلى", 19, 30, "Al-A'la"),
        QuranSurah(88, "الغاشية", 26, 30, "Al-Ghashiyah"),
        QuranSurah(89, "الفجر", 30, 30, "Al-Fajr"),
        QuranSurah(90, "البلد", 20, 30, "Al-Balad"),
        QuranSurah(91, "الشمس", 15, 30, "Ash-Shams"),
        QuranSurah(92, "الليل", 21, 30, "Al-Layl"),
        QuranSurah(93, "الضحى", 11, 30, "Ad-Duha"),
        QuranSurah(94, "الشرح", 8, 30, "Ash-Sharh"),
        QuranSurah(95, "التين", 8, 30, "At-Tin"),
        QuranSurah(96, "العلق", 19, 30, "Al-'Alaq"),
        QuranSurah(97, "القدر", 5, 30, "Al-Qadr"),
        QuranSurah(98, "البينة", 8, 30, "Al-Bayyinah"),
        QuranSurah(99, "الزلزلة", 8, 30, "Az-Zalzalah"),
        QuranSurah(100, "العاديات", 11, 30, "Al-'Adiyat"),
        QuranSurah(101, "القارعة", 11, 30, "Al-Qari'ah"),
        QuranSurah(102, "التكاثر", 8, 30, "At-Takathur"),
        QuranSurah(103, "العصر", 3, 30, "Al-'Asr"),
        QuranSurah(104, "الهمزة", 9, 30, "Al-Humazah"),
        QuranSurah(105, "الفيل", 5, 30, "Al-Fil"),
        QuranSurah(106, "قريش", 4, 30, "Quraysh"),
        QuranSurah(107, "الماعون", 7, 30, "Al-Ma'un"),
        QuranSurah(108, "الكوثر", 3, 30, "Al-Kawthar"),
        QuranSurah(109, "الكافرون", 6, 30, "Al-Kafirun"),
        QuranSurah(110, "النصر", 3, 30, "An-Nasr"),
        QuranSurah(111, "المسد", 5, 30, "Al-Masad"),
        QuranSurah(112, "الإخلاص", 4, 30, "Al-Ikhlas"),
        QuranSurah(113, "الفلق", 5, 30, "Al-Falaq"),
        QuranSurah(114, "الناس", 6, 30, "An-Nas")
    )

    const val TOTAL_QURAN_AYAHS = 6236
    const val TOTAL_QURAN_SURAHS = 114

    fun getSurahByNumber(num: Int): QuranSurah? = surahs.find { it.number == num }
    fun getSurahByName(name: String): QuranSurah? = surahs.find { it.name.trim() == name.trim() }

    /**
     * Validates Ayah range:
     * - First Ayah >= 1
     * - Last Ayah <= Total Ayahs of the Surah
     * - First Ayah <= Last Ayah
     * Returns null if valid, or a localized Arabic error message if invalid.
     */
    fun validateAyahRange(surahNumber: Int, fromAyah: Int, toAyah: Int): String? {
        val surah = getSurahByNumber(surahNumber)
            ?: return "السورة المحددة غير موجودة في المصحف"
        if (fromAyah < 1) {
            return "الآية الأولى يجب أن تكون 1 على الأقل"
        }
        if (toAyah > surah.totalAyahs) {
            return "الآية الأخيرة (${toAyah}) تتجاوز عدد آيات سورة ${surah.name} (${surah.totalAyahs} آية)"
        }
        if (fromAyah > toAyah) {
            return "آية البداية (${fromAyah}) لا يمكن أن تكون بعد آية النهاية (${toAyah})"
        }
        return null
    }

    fun isValidAyahRange(surahNumber: Int, fromAyah: Int, toAyah: Int): Boolean {
        return validateAyahRange(surahNumber, fromAyah, toAyah) == null
    }
}
