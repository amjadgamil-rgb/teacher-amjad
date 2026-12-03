package com.example.domain.model

object SmartMessageTemplatesProvider {
    fun getTemplates(sectionId: String): List<SmartMessageTemplate> {
        val quranTemplates = listOf(
            SmartMessageTemplate(
                id = "quran_praise_excellent",
                title = "تميز في الحفظ والإتقان",
                category = MessageCategory.COMMENDATION,
                templateBody = "السلام عليكم ورحمة الله وبركاته، نود إشادتكم بتميز الطالب المبارك {studentName} اليوم في حلقة القرآن الكريم، حيث أتم التسميع بدرجة إتقان ممتازة وتجويد متقن، بارك الله في جهوده ونفع به.",
                defaultPriority = MessagePriority.NORMAL,
                applicableSection = "quran"
            ),
            SmartMessageTemplate(
                id = "quran_revision_needed",
                title = "تنبيه لمراجعة الورد القرآني",
                category = MessageCategory.QURAN_PROGRESS,
                templateBody = "السلام عليكم ورحمة الله، نحيطكم علماً بأن الطالب {studentName} يحتاج إلى تكثيف مراجعة سورة {surahName} في المنزل لترسيخ الحفظ وتثبيت الآيات قبل موعد الاختبار القادم.",
                defaultPriority = MessagePriority.IMPORTANT,
                applicableSection = "quran"
            ),
            SmartMessageTemplate(
                id = "quran_absence_alert",
                title = "تنبيه غياب عن الحلقة القرآنية",
                category = MessageCategory.ATTENDANCE_ALERT,
                templateBody = "السلام عليكم ورحمة الله، تغيب الطالب {studentName} اليوم عن جلسة حلقة ربيعة بن كعب الأسلمي. نرجو منكم متابعة سبب الغياب وإشعارنا والحرص على تعويض الورد.",
                defaultPriority = MessagePriority.IMPORTANT,
                applicableSection = "quran"
            ),
            SmartMessageTemplate(
                id = "quran_exam_ready",
                title = "جاهزية لاختبار جزء قرآني",
                category = MessageCategory.EXAM_RESULT,
                templateBody = "نبارك لكم وللطالب {studentName} استكماله المقرر بنجاح وترشيحه لدخول اختبار الجزء القرآني في الموعد المحدد. نسأل الله له التوفيق والسداد.",
                defaultPriority = MessagePriority.NORMAL,
                applicableSection = "quran"
            )
        )

        val schoolTemplates = listOf(
            SmartMessageTemplate(
                id = "school_homework_missing",
                title = "متابعة عدم تسليم الواجب المدرسي",
                category = MessageCategory.ASSIGNMENT_REMINDER,
                templateBody = "السلام عليكم ورحمة الله، نود إحاطتكم بأن الطالب {studentName} لم يقم بتسليم الواجب المدرسي المقرر لمادة {subjectName}. نرجو منكم حثه على إنجازه وتسليمه غداً.",
                defaultPriority = MessagePriority.IMPORTANT,
                applicableSection = "school"
            ),
            SmartMessageTemplate(
                id = "school_exam_congratulations",
                title = "تهنئة بنتيجة الاختبار والدرجة الكاملة",
                category = MessageCategory.COMMENDATION,
                templateBody = "يسر إدارة الفصل ومعلم المادة تهنئتكم بحصول الطالب {studentName} على درجة متميزة في اختبار المادة الأخير. متمنين له دوام التفوق والنجاح.",
                defaultPriority = MessagePriority.NORMAL,
                applicableSection = "school"
            ),
            SmartMessageTemplate(
                id = "school_behavior_note",
                title = "ملاحظة تربوية وسلوكية في الصف",
                category = MessageCategory.BEHAVIORAL,
                templateBody = "السلام عليكم، نرجو التكرم بالحديث مع الطالب {studentName} بشأن التركيز والمشاركة الفعالة أثناء الحصص الدراسية للارتقاء بمستواه التحصيلي.",
                defaultPriority = MessagePriority.NORMAL,
                applicableSection = "school"
            ),
            SmartMessageTemplate(
                id = "school_urgent_meeting",
                title = "دعوة للتواصل بخصوص المستوى الدراسي",
                category = MessageCategory.URGENT_ADMINISTRATIVE,
                templateBody = "السلام عليكم ورحمة الله، نرجو التكرم بالتواصل معنا في المدرسة أو عبر مركز الرسائل لمناقشة الخطة التعليمية للطالب {studentName}.",
                defaultPriority = MessagePriority.URGENT,
                applicableSection = "school"
            )
        )

        return when (sectionId.lowercase()) {
            "quran" -> quranTemplates
            "school" -> schoolTemplates
            else -> quranTemplates + schoolTemplates
        }
    }
}
