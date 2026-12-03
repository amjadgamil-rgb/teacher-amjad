package com.example

import com.example.domain.model.Notification
import com.example.domain.model.NotificationSettings
import com.example.domain.model.NotificationType
import com.example.domain.model.PerformanceLevel
import com.example.domain.model.QuranData
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun testNotificationDefaultSettings() {
        val settings = NotificationSettings()
        assertTrue(settings.examsEnabled)
        assertTrue(settings.assignmentsEnabled)
        assertTrue(settings.announcementsEnabled)
        assertTrue(settings.attendanceEnabled)
        assertTrue(settings.quranEnabled)
    }

    @Test
    fun testNotificationModelAttributes() {
        val notif = Notification(
            id = "notif_1",
            title = "اختبار جديد",
            message = "تم نشر اختبار جديد",
            type = NotificationType.NEW_EXAM,
            targetUserId = "student_1",
            relatedId = "exam_101",
            relatedType = "exam",
            isRead = false,
            createdAt = System.currentTimeMillis()
        )
        assertEquals("notif_1", notif.id)
        assertEquals(NotificationType.NEW_EXAM, notif.type)
        assertEquals("exam_101", notif.relatedId)
        assertFalse(notif.isRead)
    }

    @Test
    fun testQuranDataSurahs() {
        assertEquals(114, QuranData.surahs.size)
        val fatihah = QuranData.getSurahByNumber(1)
        assertNotNull(fatihah)
        assertEquals("الفاتحة", fatihah?.name)
        assertEquals(7, fatihah?.totalAyahs)
    }

    @Test
    fun testPerformanceLevel() {
        assertEquals(PerformanceLevel.EXCELLENT, PerformanceLevel.fromScore(95))
        assertEquals(PerformanceLevel.VERY_GOOD, PerformanceLevel.fromScore(85))
        assertEquals(PerformanceLevel.GOOD, PerformanceLevel.fromScore(75))
        assertEquals(PerformanceLevel.ACCEPTABLE, PerformanceLevel.fromScore(65))
        assertEquals(PerformanceLevel.NEEDS_FOLLOW_UP, PerformanceLevel.fromScore(50))
    }
}

