package com.example.domain.util

import com.example.domain.repository.AppRepository
import java.util.concurrent.ThreadLocalRandom

object ExamCodeGenerator {
    /**
     * Generates a 6-digit numeric access code string, e.g. "482731".
     */
    fun generateRawCode(): String {
        val code = ThreadLocalRandom.current().nextInt(100000, 1000000)
        return code.toString()
    }

    /**
     * Generates a unique 6-digit access code by checking against repository.
     */
    suspend fun generateUniqueCode(repository: AppRepository, excludeExamId: String = ""): String {
        var attempts = 0
        var candidate = generateRawCode()
        while (attempts < 10) {
            val isUnique = repository.isAccessCodeUnique(candidate, excludeExamId)
            if (isUnique) return candidate
            candidate = generateRawCode()
            attempts++
        }
        return candidate
    }
}
