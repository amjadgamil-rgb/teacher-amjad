package com.example.domain.util

import com.example.domain.model.Question
import com.example.domain.model.QuestionType
import java.util.Locale

object ExamAnswerEvaluator {

    private val TASHKEEL_REGEX = Regex("[\\u064B-\\u065F\\u0670]")
    private val PUNCTUATION_REGEX = Regex("[.,،؛:!؟?_\\-–—\"'\\(\\)\\[\\]\\{\\}]")
    private val MULTI_SPACE_REGEX = Regex("\\s+")

    /**
     * Normalizes Arabic text by removing tashkeel, standardizing letters, removing punctuation,
     * and collapsing whitespace.
     */
    fun normalizeArabic(text: String?): String {
        if (text.isNullOrBlank()) return ""
        var normalized = text.trim()

        // 1. Remove Tashkeel (harakat)
        normalized = TASHKEEL_REGEX.replace(normalized, "")

        // 2. Standardize Alefs
        normalized = normalized
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ٱ', 'ا')

        // 3. Standardize Taa Marbuta & Haa
        normalized = normalized.replace('ة', 'ه')

        // 4. Standardize Yaa & Alef Maqsura
        normalized = normalized
            .replace('ى', 'ي')
            .replace('ئ', 'ي')

        // 5. Standardize Persian/Urdu variations
        normalized = normalized
            .replace('ك', 'ك')
            .replace('ڪ', 'ك')

        // 6. Remove punctuation
        normalized = PUNCTUATION_REGEX.replace(normalized, " ")

        // 7. Collapse spaces and lowercase English
        normalized = MULTI_SPACE_REGEX.replace(normalized, " ").trim()
        return normalized.lowercase(Locale.ROOT)
    }

    /**
     * Determines whether a student's answer matches the correct answer based on QuestionType.
     */
    fun isAnswerCorrect(
        question: Question,
        studentAnswer: String
    ): Boolean {
        if (studentAnswer.isBlank()) return false

        return when (question.type) {
            QuestionType.TRUE_FALSE -> {
                val studentBool = parseBooleanAnswer(studentAnswer)
                val correctBool = parseBooleanAnswer(question.correctAnswer)
                studentBool != null && studentBool == correctBool
            }

            QuestionType.MULTIPLE_CHOICE -> {
                val normStudent = normalizeArabic(studentAnswer)
                val normCorrect = normalizeArabic(question.correctAnswer)

                if (normStudent == normCorrect) return true

                // Check option matching (e.g. index or letter like "أ", "ب", "1", "2")
                val correctOptionIndex = question.options.indexOfFirst {
                    normalizeArabic(it) == normCorrect
                }

                if (correctOptionIndex >= 0) {
                    val studentOptionIndex = question.options.indexOfFirst {
                        normalizeArabic(it) == normStudent
                    }
                    if (studentOptionIndex == correctOptionIndex) return true

                    // Check if student answer is an option letter/number
                    val indexFromLetter = parseOptionIndex(studentAnswer)
                    if (indexFromLetter == correctOptionIndex) return true
                }

                false
            }

            QuestionType.SHORT_ANSWER -> {
                if (question.correctAnswer.isBlank()) {
                    // Requires teacher review
                    false
                } else {
                    val normStudent = normalizeArabic(studentAnswer)
                    val normCorrect = normalizeArabic(question.correctAnswer)
                    normStudent == normCorrect
                }
            }

            QuestionType.ESSAY -> {
                // Essays require teacher manual evaluation
                false
            }
        }
    }

    /**
     * Evaluates question points automatically for objective questions (MCQ, True/False).
     */
    fun evaluateQuestionPoints(
        question: Question,
        studentAnswer: String,
        teacherAssignedScore: Int? = null
    ): Int {
        if (teacherAssignedScore != null) {
            return teacherAssignedScore.coerceIn(0, question.points)
        }

        if (question.isEssay) {
            return 0
        }

        return if (isAnswerCorrect(question, studentAnswer)) question.points else 0
    }

    private fun parseBooleanAnswer(raw: String): Boolean? {
        val norm = normalizeArabic(raw)
        return when (norm) {
            "صح", "صحيح", "صواب", "نعم", "true", "t", "1" -> true
            "خطا", "خطأ", "غلط", "لا", "false", "f", "0" -> false
            else -> null
        }
    }

    private fun parseOptionIndex(raw: String): Int? {
        val norm = normalizeArabic(raw)
        return when (norm) {
            "ا", "أ", "a", "1", "الاول", "الاولى" -> 0
            "ب", "b", "2", "الثاني", "الثانيه" -> 1
            "ج", "c", "3", "الثالث", "الثالثه" -> 2
            "د", "d", "4", "الرابع", "الرابعه" -> 3
            "ه", "e", "5", "الخامس", "الخامسه" -> 4
            else -> null
        }
    }
}
