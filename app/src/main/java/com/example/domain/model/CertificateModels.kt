package com.example.domain.model

import androidx.compose.runtime.Immutable

/**
 * أنواع شهادات التقدير والتحفيز المعتمدة في النظام
 */
enum class CertificateType(
    val title: String,
    val iconEmoji: String,
    val defaultBadge: String,
    val defaultTitle: String,
    val defaultAppreciationText: String
) {
    QURAN_EXCELLENCE(
        title = "حفظ وإتقان القرآن الكريم",
        iconEmoji = "🕌",
        defaultBadge = "فارس الحفظ والتلاوة",
        defaultTitle = "شهادة تفوق وإتقان في حفظ القرآن الكريم",
        defaultAppreciationText = "يسر حلقة ربيعة بن كعب الأسلمي لتحفيظ القرآن الكريم أن تمنح هذه الشهادة المباركة للطالب المتميز تقديراً لجهوده الطيبة وعلو همته في حفظ ومراجعة آيات الذكر الحكيم وإتقان التلاوة والتجويد، سائلين الله له دوام التوفيق والرفعة في الدارين."
    ),
    ACADEMIC_EXCELLENCE(
        title = "تفوق وتميز دراسي عام",
        iconEmoji = "🎓",
        defaultBadge = "وسام التميز الأكاديمي",
        defaultTitle = "شهادة تفوق وتميز دراسي",
        defaultAppreciationText = "تتقدم إدارة المدرسة والمعلم بخالص التقدير والاعتزاز للطالب المتفوق على تميزه الدراسي الباهر وحصوله على أعلى المراتب في الاختبارات والواجبات المدرسية، متمنين له مستقبلاً زاهراً حافلاً بالعلم والإنجاز."
    ),
    PERFECT_ATTENDANCE(
        title = "انضباط ومواظبة تامة",
        iconEmoji = "⭐",
        defaultBadge = "نجم الانضباط والمواظبة",
        defaultTitle = "شهادة شكر وتقدير للمواظبة التامة",
        defaultAppreciationText = "نظير التزامه النموذجي ومواظبته التامة وحضوره اليومي المنتظم دون أي غياب أو تأخير، وتمتعه بروح الانضباط والمسؤولية العالية التي تجعله قدوة حسنة لزملائه."
    ),
    MORAL_EXCELLENCE(
        title = "حسن سيرة وسلوك متميز",
        iconEmoji = "💎",
        defaultBadge = "درع الأدب والخلق الرفيع",
        defaultTitle = "وسام الشرف والأخلاق الفاضلة",
        defaultAppreciationText = "تقديراً لأخلاقه الفاضلة وسلوكه المثالي وتعامله الراقي مع زملائه ومعلميه، وتجسيده للقيم الإسلامية النبيلة وحرصه على التعاون والخير."
    ),
    CUSTOM(
        title = "شهادة شكر وتقدير مخصصة",
        iconEmoji = "📜",
        defaultBadge = "وسام الإبداع والهمة العالية",
        defaultTitle = "شهادة شكر وتقدير خاصة",
        defaultAppreciationText = "تقديراً للمشاركة الفعالة والاجتهاد المستمر والحرص الدائم على التميز وبذل أقصى درجات العطاء والهمة العالية في مختلف الأنشطة التعليمية."
    )
}

/**
 * أنماط الإطارات والسمات الجمالية للشهادة
 */
enum class CertificateFrameTheme(
    val displayName: String,
    val primaryColorHex: Long,
    val secondaryColorHex: Long,
    val borderColorHex: Long,
    val ribbonColorHex: Long
) {
    ROYAL_GOLD(
        displayName = "الذهب الملكي",
        primaryColorHex = 0xFFD4AF37,
        secondaryColorHex = 0xFFFFFBEB,
        borderColorHex = 0xFFEAB308,
        ribbonColorHex = 0xFFCA8A04
    ),
    EMERALD_ISLAMIC(
        displayName = "الزمرد الإسلامي",
        primaryColorHex = 0xFF10B981,
        secondaryColorHex = 0xFFECFDF5,
        borderColorHex = 0xFF059669,
        ribbonColorHex = 0xFF047857
    ),
    SAPPHIRE_BLUE(
        displayName = "الياقوت الأزرق",
        primaryColorHex = 0xFF3B82F6,
        secondaryColorHex = 0xFFEFF6FF,
        borderColorHex = 0xFF2563EB,
        ribbonColorHex = 0xFF1D4ED8
    ),
    RUBY_VELVET(
        displayName = "العنابي الفاخر",
        primaryColorHex = 0xFFF43F5E,
        secondaryColorHex = 0xFFFFF1F2,
        borderColorHex = 0xFFE11D48,
        ribbonColorHex = 0xFFBE123C
    )
}

/**
 * وثيقة شهادة التقدير
 */
@Immutable
data class StudentCertificate(
    val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val studentNumber: String = "",
    val sectionName: String = "",
    val certificateType: CertificateType = CertificateType.QURAN_EXCELLENCE,
    val title: String = "",
    val badgeTitle: String = "",
    val appreciationText: String = "",
    val issueDate: String = "",
    val teacherName: String = "الأستاذ أمجد",
    val teacherTitle: String = "المعلم والمشرف التربوي",
    val frameTheme: CertificateFrameTheme = CertificateFrameTheme.ROYAL_GOLD,
    val rankOrScoreNote: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * عنصر طالب في لوحة الشرف
 */
@Immutable
data class HonorRollStudent(
    val student: Student,
    val rank: Int = 0,
    val overallScore: Double = 0.0,
    val attendanceRate: Double = 100.0,
    val recitationCount: Int = 0,
    val completedExamsCount: Int = 0,
    val badgeTitle: String = "",
    val badgeEmoji: String = "🥇",
    val honorTier: HonorTier = HonorTier.FIRST,
    val certificatesCount: Int = 0
)

enum class HonorTier(val title: String, val medalEmoji: String, val glowColorHex: Long) {
    FIRST("المركز الأول - وسام الذهب", "🥇", 0xFFFFD700),
    SECOND("المركز الثاني - وسام الفضة", "🥈", 0xFFC0C0C0),
    THIRD("المركز الثالث - وسام البرونز", "🥉", 0xFFCD7F32),
    HONORABLE("لوحة الشرف والتميز", "⭐", 0xFF38BDF8)
}

enum class HonorRollFilter(val title: String, val iconEmoji: String) {
    ALL("الكل", "🌟"),
    QURAN("حلقة ربيعة", "🕌"),
    SCHOOL("المدرسة الحكومية", "🏫")
}

enum class HonorRollSortCriteria(val title: String) {
    OVERALL("الترتيب العام الشامل"),
    ATTENDANCE("المواظبة والانضباط"),
    QURAN_RECITATION("التسميع والحفظ"),
    EXAMS("نتائج الاختبارات")
}
