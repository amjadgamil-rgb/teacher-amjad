package com.example.presentation.exams.importexam

import android.content.Context
import android.net.Uri
import com.example.domain.model.Question
import com.example.domain.model.QuestionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

data class ParsedExamDraft(
    val title: String = "",
    val description: String = "",
    val subject: String = "",
    val grade: String = "",
    val durationMinutes: Int = 30,
    val maxScore: Int = 0,
    val questions: List<ParsedQuestionDraft> = emptyList(),
    val warnings: List<String> = emptyList()
)

data class ParsedQuestionDraft(
    val id: String = UUID.randomUUID().toString(),
    val text: String = "",
    val type: QuestionType = QuestionType.MULTIPLE_CHOICE,
    val options: List<String> = emptyList(),
    val correctAnswer: String = "",
    val points: Int = 1,
    val instructions: String = "",
    val validationError: String? = null,
    val needsReview: Boolean = false
) {
    fun toDomainQuestion(examId: String, orderIndex: Int): Question {
        return Question(
            id = id.ifBlank { UUID.randomUUID().toString() },
            examId = examId,
            text = text.trim(),
            type = type,
            points = points.coerceAtLeast(1),
            options = options.map { it.trim() }.filter { it.isNotBlank() },
            correctAnswer = correctAnswer.trim(),
            order = orderIndex,
            instructions = instructions.trim()
        )
    }

    fun computeValidation(): ParsedQuestionDraft {
        val trimmedText = text.trim()
        if (trimmedText.isBlank()) {
            return copy(validationError = "❌ نص السؤال مفقود", needsReview = true)
        }

        when (type) {
            QuestionType.MULTIPLE_CHOICE -> {
                val validOptions = options.map { it.trim() }.filter { it.isNotBlank() }
                if (validOptions.size < 2) {
                    return copy(validationError = "⚠️ الخيارات ناقصة (مطلوب خياران على الأقل)", needsReview = true)
                }
                if (correctAnswer.isBlank()) {
                    return copy(validationError = "⚠️ الإجابة الصحيحة غير محددة", needsReview = true)
                }
                // Check if correct answer matches any option or valid letter
                val matchesOption = validOptions.any { it.equals(correctAnswer.trim(), ignoreCase = true) }
                val isLetter = correctAnswer.trim().matches(Regex("^[أ-دA-Da-d1-4]$"))
                if (!matchesOption && !isLetter) {
                    return copy(validationError = "⚠️ الإجابة الصحيحة لا تطابق أي خيار", needsReview = true)
                }
            }
            QuestionType.TRUE_FALSE -> {
                if (correctAnswer.isBlank()) {
                    return copy(validationError = "⚠️ الإجابة الصحيحة (صح/خطأ) غير محددة", needsReview = true)
                }
            }
            QuestionType.SHORT_ANSWER, QuestionType.ESSAY -> {
                // Short answer and essay can be reviewed or have an ideal answer/keywords
                if (correctAnswer.isBlank() && type == QuestionType.SHORT_ANSWER) {
                    return copy(validationError = "⚠️ يفضل تحديد الإجابة النموذجية", needsReview = true)
                }
            }
        }
        return copy(validationError = null, needsReview = false)
    }
}

enum class SupportedFileType(val label: String, val extension: String, val icon: String) {
    JSON("JSON", "json", "{}"),
    DOCX("Word", "docx", "📄"),
    XLSX("Excel", "xlsx", "📊"),
    PDF("PDF", "pdf", "📕"),
    CSV_TXT("Text / CSV", "txt", "📝")
}

class ExamImportParser(private val context: Context) {

    suspend fun parseFile(
        uri: Uri,
        fileName: String,
        onProgress: (String) -> Unit
    ): Result<ParsedExamDraft> = withContext(Dispatchers.IO) {
        try {
            onProgress("جاري قراءة الملف...")
            delay(150)

            val lowerName = fileName.lowercase()
            val result = when {
                lowerName.endsWith(".json") -> parseJson(uri, onProgress)
                lowerName.endsWith(".docx") -> parseDocx(uri, onProgress)
                lowerName.endsWith(".xlsx") -> parseXlsx(uri, onProgress)
                lowerName.endsWith(".pdf") -> parsePdf(uri, onProgress)
                lowerName.endsWith(".csv") || lowerName.endsWith(".txt") -> parseTextOrCsv(uri, onProgress)
                else -> {
                    // Try to detect by content or attempt JSON / Text
                    parseJson(uri, onProgress).recoverCatching {
                        parseTextOrCsv(uri, onProgress).getOrThrow()
                    }
                }
            }
            result
        } catch (e: Exception) {
            Result.failure(Exception("تعذر قراءة وتحليل الملف: ${e.localizedMessage ?: e.message}"))
        }
    }

    // 1. JSON Parser (Native, fast, and structured)
    private fun parseJson(uri: Uri, onProgress: (String) -> Unit): Result<ParsedExamDraft> {
        return try {
            onProgress("جاري تحليل بنية JSON...")
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return Result.failure(Exception("تعذر فتح ملف JSON"))
            val content = inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }

            val json = JSONObject(content)
            val title = json.optString("title", json.optString("name", "اختبار مستورد"))
            val description = json.optString("description", "")
            val subject = json.optString("subject", "")
            val grade = json.optString("grade", "")
            val durationMinutes = json.optInt("durationMinutes", json.optInt("duration", 30))
            var maxScore = json.optInt("maxScore", json.optInt("totalScore", 0))

            onProgress("جاري استخراج الأسئلة...")
            val questionsArray = json.optJSONArray("questions") ?: json.optJSONArray("items") ?: JSONArray()
            val questionsList = mutableListOf<ParsedQuestionDraft>()

            for (i in 0 until questionsArray.length()) {
                val qObj = questionsArray.getJSONObject(i)
                val text = qObj.optString("text", qObj.optString("question", ""))
                val typeStr = qObj.optString("type", "MULTIPLE_CHOICE")
                val type = mapTypeString(typeStr)
                val points = qObj.optInt("points", qObj.optInt("score", 1)).coerceAtLeast(1)
                val correctAnswer = qObj.optString("correctAnswer", qObj.optString("answer", ""))
                val instructions = qObj.optString("instructions", "")

                val options = mutableListOf<String>()
                val optsArray = qObj.optJSONArray("options") ?: qObj.optJSONArray("choices")
                if (optsArray != null) {
                    for (j in 0 until optsArray.length()) {
                        options.add(optsArray.optString(j))
                    }
                }

                val draft = ParsedQuestionDraft(
                    id = UUID.randomUUID().toString(),
                    text = text,
                    type = type,
                    options = options,
                    correctAnswer = correctAnswer,
                    points = points,
                    instructions = instructions
                ).computeValidation()

                questionsList.add(draft)
            }

            onProgress("تم العثور على ${questionsList.size} سؤالاً...")
            if (maxScore <= 0) {
                maxScore = questionsList.sumOf { it.points }.coerceAtLeast(1)
            }

            if (questionsList.isEmpty()) {
                return Result.failure(Exception("لم يتم العثور على أي أسئلة داخل ملف JSON"))
            }

            Result.success(
                ParsedExamDraft(
                    title = title,
                    description = description,
                    subject = subject,
                    grade = grade,
                    durationMinutes = durationMinutes,
                    maxScore = maxScore,
                    questions = questionsList
                )
            )
        } catch (e: Exception) {
            Result.failure(Exception("تنسيق JSON غير صالح أو به أخطاء بنيوية: ${e.message}"))
        }
    }

    // 2. DOCX Parser (Standard OOXML Extraction from word/document.xml)
    private fun parseDocx(uri: Uri, onProgress: (String) -> Unit): Result<ParsedExamDraft> {
        return try {
            onProgress("جاري فك حزمة مستند Word (DOCX)...")
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return Result.failure(Exception("تعذر فتح ملف Word"))

            val zip = ZipInputStream(inputStream)
            var entry: ZipEntry? = zip.nextEntry
            var xmlContent = ""
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    xmlContent = zip.bufferedReader(Charsets.UTF_8).readText()
                    break
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
            zip.close()

            if (xmlContent.isBlank()) {
                return Result.failure(Exception("تعذر استخراج النص من ملف Word"))
            }

            onProgress("جاري استخراج الفقرات والنصوص...")
            // Extract paragraphs from <w:p> tags, and text runs from <w:t> tags
            val paragraphs = mutableListOf<String>()
            val pRegex = Regex("<w:p(?: [^>]*)?>(.*?)</w:p>", RegexOption.DOT_MATCHES_ALL)
            val tRegex = Regex("<w:t(?: [^>]*)?>(.*?)</w:t>", RegexOption.DOT_MATCHES_ALL)

            for (match in pRegex.findAll(xmlContent)) {
                val pBody = match.groupValues[1]
                val pText = tRegex.findAll(pBody).joinToString("") { it.groupValues[1] }.trim()
                if (pText.isNotBlank()) {
                    paragraphs.add(pText)
                }
            }

            if (paragraphs.isEmpty()) {
                return Result.failure(Exception("ملف Word فارغ أو لم يتم العثور على فقرات نصية مقروءة"))
            }

            onProgress("جاري تحليل الأسئلة والخيارات والإجابات...")
            val parsed = parseLinesToExam(paragraphs, "اختبار مستند Word")
            Result.success(parsed)
        } catch (e: Exception) {
            Result.failure(Exception("حدث خطأ أثناء معالجة ملف Word: ${e.message}"))
        }
    }

    // 3. XLSX Parser (Standard OOXML Extraction from sharedStrings.xml & sheet1.xml)
    private fun parseXlsx(uri: Uri, onProgress: (String) -> Unit): Result<ParsedExamDraft> {
        return try {
            onProgress("جاري فك حزمة جدول Excel (XLSX)...")
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return Result.failure(Exception("تعذر فتح ملف Excel"))

            val zip = ZipInputStream(inputStream)
            var entry: ZipEntry? = zip.nextEntry
            var sharedStringsXml = ""
            val sheetXmls = mutableMapOf<String, String>()

            while (entry != null) {
                when {
                    entry.name == "xl/sharedStrings.xml" -> {
                        sharedStringsXml = zip.bufferedReader(Charsets.UTF_8).readText()
                    }
                    entry.name.startsWith("xl/worksheets/sheet") && entry.name.endsWith(".xml") -> {
                        sheetXmls[entry.name] = zip.bufferedReader(Charsets.UTF_8).readText()
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
            zip.close()

            // 1. Parse shared strings
            val sharedStrings = mutableListOf<String>()
            if (sharedStringsXml.isNotBlank()) {
                val siRegex = Regex("<si>(.*?)</si>", RegexOption.DOT_MATCHES_ALL)
                val tRegex = Regex("<t(?: [^>]*)?>(.*?)</t>", RegexOption.DOT_MATCHES_ALL)
                for (siMatch in siRegex.findAll(sharedStringsXml)) {
                    val body = siMatch.groupValues[1]
                    val text = tRegex.findAll(body).joinToString("") { it.groupValues[1] }
                    sharedStrings.add(text)
                }
            }

            // 2. Parse first sheet rows
            val firstSheet = sheetXmls["xl/worksheets/sheet1.xml"] ?: sheetXmls.values.firstOrNull()
            if (firstSheet == null) {
                return Result.failure(Exception("لم يتم العثور على أوراق عمل داخل ملف Excel"))
            }

            onProgress("جاري قراءة صفوف وأعمدة الجدول...")
            val rows = mutableListOf<List<String>>()
            val rowRegex = Regex("<row(?: [^>]*)?>(.*?)</row>", RegexOption.DOT_MATCHES_ALL)
            val cRegex = Regex("<c r=\"([A-Z]+)[0-9]+\"(?: [^>]*)*?(?: t=\"([a-z]+)\")?[^>]*>(?:<v>(.*?)</v>)?(?:<is><t>(.*?)</t></is>)?</c>", RegexOption.DOT_MATCHES_ALL)

            for (rMatch in rowRegex.findAll(firstSheet)) {
                val rowBody = rMatch.groupValues[1]
                val cellsMap = mutableMapOf<Int, String>()

                for (cMatch in cRegex.findAll(rowBody)) {
                    val colLetters = cMatch.groupValues[1]
                    val colIndex = colLettersToIndex(colLetters)
                    val typeAttr = cMatch.groupValues[2]
                    val value = cMatch.groupValues[3]
                    val inlineStr = cMatch.groupValues[4]

                    var cellText = ""
                    when {
                        typeAttr == "s" && value.isNotBlank() -> {
                            val strIdx = value.toIntOrNull() ?: -1
                            if (strIdx in 0 until sharedStrings.size) {
                                cellText = sharedStrings[strIdx]
                            }
                        }
                        inlineStr.isNotBlank() -> cellText = inlineStr
                        value.isNotBlank() -> cellText = value
                    }
                    cellsMap[colIndex] = cellText.trim()
                }

                if (cellsMap.isNotEmpty()) {
                    val maxIdx = cellsMap.keys.maxOrNull() ?: 0
                    val rowList = (0..maxIdx).map { cellsMap[it] ?: "" }
                    if (rowList.any { it.isNotBlank() }) {
                        rows.add(rowList)
                    }
                }
            }

            if (rows.isEmpty()) {
                return Result.failure(Exception("جدول Excel فارغ ولا يحتوي على بيانات"))
            }

            onProgress("جاري تحليل أسئلة الجدول...")
            val parsed = parseExcelRowsToExam(rows)
            Result.success(parsed)
        } catch (e: Exception) {
            Result.failure(Exception("حدث خطأ أثناء معالجة ملف Excel: ${e.message}"))
        }
    }

    // 4. PDF Parser (Pure Text stream extractor)
    private fun parsePdf(uri: Uri, onProgress: (String) -> Unit): Result<ParsedExamDraft> {
        return try {
            onProgress("جاري قراءة ملف PDF واستخراج النصوص...")
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return Result.failure(Exception("تعذر فتح ملف PDF"))

            val rawBytes = inputStream.readBytes()
            inputStream.close()

            val extractedLines = extractTextFromPdfBytes(rawBytes)
            if (extractedLines.isEmpty()) {
                return Result.failure(
                    Exception("تعذر استخراج نص مقروء من ملف PDF. إذا كان الملف صورة ممسوحة ضوئيًا (Scanned)، يرجى تحويله إلى Word أو Excel أو إدخاله عبر نص مدعوم.")
                )
            }

            onProgress("جاري استخراج الأسئلة من نصوص PDF...")
            val parsed = parseLinesToExam(extractedLines, "اختبار من ملف PDF")
            Result.success(parsed)
        } catch (e: Exception) {
            Result.failure(Exception("حدث خطأ أثناء تحليل PDF: ${e.message}"))
        }
    }

    // 5. CSV or Plain Text Parser
    private fun parseTextOrCsv(uri: Uri, onProgress: (String) -> Unit): Result<ParsedExamDraft> {
        return try {
            onProgress("جاري قراءة الملف النصي...")
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return Result.failure(Exception("تعذر فتح الملف"))

            val lines = inputStream.bufferedReader(Charsets.UTF_8).readLines().map { it.trim() }.filter { it.isNotBlank() }
            if (lines.isEmpty()) {
                return Result.failure(Exception("الملف فارغ"))
            }

            // Check if CSV
            if (lines.any { it.contains(",") || it.contains("\t") || it.contains(";") }) {
                val delimiter = when {
                    lines.first().contains(",") -> ","
                    lines.first().contains("\t") -> "\t"
                    lines.first().contains(";") -> ";"
                    else -> ","
                }
                val rows = lines.map { line ->
                    line.split(delimiter).map { it.trim().removeSurrounding("\"") }
                }
                return Result.success(parseExcelRowsToExam(rows))
            }

            val parsed = parseLinesToExam(lines, "اختبار مستورد")
            Result.success(parsed)
        } catch (e: Exception) {
            Result.failure(Exception("تعذر قراءة الملف النصي: ${e.message}"))
        }
    }

    // Convert column letters (e.g. A, B, AA) to 0-based index
    private fun colLettersToIndex(letters: String): Int {
        var result = 0
        for (char in letters) {
            if (char in 'A'..'Z') {
                result = result * 26 + (char - 'A' + 1)
            }
        }
        return (result - 1).coerceAtLeast(0)
    }

    // Heuristic parser for Excel table rows
    private fun parseExcelRowsToExam(rows: List<List<String>>): ParsedExamDraft {
        var headerIndex = -1
        var colQuestion = -1
        var colType = -1
        var colOptA = -1
        var colOptB = -1
        var colOptC = -1
        var colOptD = -1
        var colAnswer = -1
        var colScore = -1

        for (i in 0 until minOf(5, rows.size)) {
            val row = rows[i]
            for ((idx, cell) in row.withIndex()) {
                val clean = cell.trim().lowercase()
                when {
                    clean.contains("سؤال") || clean.contains("question") || clean.contains("النص") -> colQuestion = idx
                    clean.contains("نوع") || clean.contains("type") -> colType = idx
                    clean.contains("خيار أ") || clean.contains("أ") || clean.contains("option a") || clean.contains("a") -> if (colOptA == -1) colOptA = idx
                    clean.contains("خيار ب") || clean.contains("ب") || clean.contains("option b") || clean.contains("b") -> if (colOptB == -1) colOptB = idx
                    clean.contains("خيار ج") || clean.contains("ج") || clean.contains("option c") || clean.contains("c") -> if (colOptC == -1) colOptC = idx
                    clean.contains("خيار د") || clean.contains("د") || clean.contains("option d") || clean.contains("d") -> if (colOptD == -1) colOptD = idx
                    clean.contains("إجابة") || clean.contains("اجابة") || clean.contains("answer") || clean.contains("الحل") || clean.contains("الصحيحة") -> colAnswer = idx
                    clean.contains("درجة") || clean.contains("درجه") || clean.contains("score") || clean.contains("points") || clean.contains("علامة") -> colScore = idx
                }
            }
            if (colQuestion != -1) {
                headerIndex = i
                break
            }
        }

        val questionsList = mutableListOf<ParsedQuestionDraft>()
        val startRow = if (headerIndex != -1) headerIndex + 1 else 0

        for (r in startRow until rows.size) {
            val row = rows[r]
            if (row.all { it.isBlank() }) continue

            val text = if (colQuestion != -1 && colQuestion < row.size) row[colQuestion] else row.getOrNull(1) ?: row.getOrNull(0) ?: ""
            if (text.isBlank() || text.startsWith("السؤال") && text.length <= 8 && text.endsWith(":")) continue

            val typeStr = if (colType != -1 && colType < row.size) row[colType] else ""
            val type = mapTypeString(typeStr)

            val options = mutableListOf<String>()
            if (colOptA != -1 && colOptA < row.size && row[colOptA].isNotBlank()) options.add(row[colOptA])
            if (colOptB != -1 && colOptB < row.size && row[colOptB].isNotBlank()) options.add(row[colOptB])
            if (colOptC != -1 && colOptC < row.size && row[colOptC].isNotBlank()) options.add(row[colOptC])
            if (colOptD != -1 && colOptD < row.size && row[colOptD].isNotBlank()) options.add(row[colOptD])

            // If options weren't assigned by header, take consecutive cells after question
            if (options.isEmpty() && (type == QuestionType.MULTIPLE_CHOICE)) {
                for (c in 2..5) {
                    if (c < row.size && row[c].isNotBlank()) {
                        options.add(row[c])
                    }
                }
            }

            var answer = if (colAnswer != -1 && colAnswer < row.size) row[colAnswer] else ""
            val scoreStr = if (colScore != -1 && colScore < row.size) row[colScore] else "1"
            val points = scoreStr.toIntOrNull() ?: 1

            // If answer is specified as letter (أ, ب, ج, د), resolve to actual option text if available
            answer = resolveAnswerLetter(answer, options)

            val draft = ParsedQuestionDraft(
                id = UUID.randomUUID().toString(),
                text = text,
                type = type,
                options = options,
                correctAnswer = answer,
                points = points.coerceAtLeast(1)
            ).computeValidation()

            questionsList.add(draft)
        }

        val totalScore = questionsList.sumOf { it.points }.coerceAtLeast(1)
        return ParsedExamDraft(
            title = "اختبار مستورد من جدول",
            durationMinutes = 30,
            maxScore = totalScore,
            questions = questionsList
        )
    }

    // Flexible text line parser (for Word, PDF, Plaintext)
    private fun parseLinesToExam(lines: List<String>, defaultTitle: String): ParsedExamDraft {
        var examTitle = defaultTitle
        var subject = ""
        var grade = ""
        var duration = 30
        val questionsList = mutableListOf<ParsedQuestionDraft>()

        var currentText = ""
        var currentType = QuestionType.MULTIPLE_CHOICE
        val currentOptions = mutableListOf<String>()
        var currentAnswer = ""
        var currentPoints = 1
        var currentInstructions = ""

        fun commitCurrentQuestion() {
            if (currentText.isNotBlank()) {
                val resolvedAnswer = resolveAnswerLetter(currentAnswer, currentOptions)
                val draft = ParsedQuestionDraft(
                    id = UUID.randomUUID().toString(),
                    text = currentText.trim(),
                    type = currentType,
                    options = currentOptions.toList(),
                    correctAnswer = resolvedAnswer,
                    points = currentPoints.coerceAtLeast(1),
                    instructions = currentInstructions
                ).computeValidation()
                questionsList.add(draft)
            }
            currentText = ""
            currentType = QuestionType.MULTIPLE_CHOICE
            currentOptions.clear()
            currentAnswer = ""
            currentPoints = 1
            currentInstructions = ""
        }

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isBlank()) continue

            // Check if header line (title, subject, duration, etc.)
            when {
                trimmed.startsWith("عنوان الاختبار:") || trimmed.startsWith("اسم الاختبار:") || trimmed.startsWith("الاختبار:") -> {
                    examTitle = trimmed.substringAfter(":").trim()
                    continue
                }
                trimmed.startsWith("المادة:") || trimmed.startsWith("مادة:") -> {
                    subject = trimmed.substringAfter(":").trim()
                    continue
                }
                trimmed.startsWith("الصف:") || trimmed.startsWith("المستوى:") -> {
                    grade = trimmed.substringAfter(":").trim()
                    continue
                }
                trimmed.startsWith("المدة:") || trimmed.startsWith("مدة الاختبار:") -> {
                    val num = Regex("\\d+").find(trimmed)?.value?.toIntOrNull()
                    if (num != null) duration = num
                    continue
                }
            }

            // Question Header detection: "سؤال 1:", "السؤال الأول:", "1)", "1 -", "Q1:"
            val isQuestionHeader = trimmed.matches(Regex("^(?:السؤال|سؤال|س|Question|Q)?\\s*\\d+[:\\-\\.\\)].*")) ||
                    trimmed.startsWith("السؤال الأول") || trimmed.startsWith("السؤال الثاني") ||
                    trimmed.startsWith("السؤال الثالث") || trimmed.startsWith("السؤال الرابع")

            if (isQuestionHeader) {
                commitCurrentQuestion()
                val questionBody = trimmed.replace(Regex("^(?:السؤال|سؤال|س|Question|Q)?\\s*\\d+[:\\-\\.\\)]\\s*"), "")
                currentText = questionBody.ifBlank { trimmed }
                continue
            }

            // Type declaration: "النوع: اختيار من متعدد"
            if (trimmed.startsWith("النوع:") || trimmed.startsWith("نوع السؤال:")) {
                val tStr = trimmed.substringAfter(":").trim()
                currentType = mapTypeString(tStr)
                continue
            }

            // Options detection: "أ)", "ب-", "1.", "A)", "[ ]"
            val isOption = trimmed.matches(Regex("^[أ-دA-Da-d1-4][\\)\\-\\.\\:]\\s*.*")) ||
                    trimmed.startsWith("•") || trimmed.startsWith("-") || trimmed.startsWith("[ ]") ||
                    trimmed.startsWith("الخيار أ:") || trimmed.startsWith("الخيار ب:") ||
                    trimmed.startsWith("الخيار ج:") || trimmed.startsWith("الخيار د:")

            if (isOption) {
                val optText = trimmed.replace(Regex("^[أ-دA-Da-d1-4][\\)\\-\\.\\:]\\s*"), "")
                    .replace(Regex("^(?:•|-|\\[ \\]|الخيار [أ-د]:)\\s*"), "")
                    .trim()
                if (optText.isNotBlank()) {
                    currentOptions.add(optText)
                }
                continue
            }

            // Answer declaration: "الإجابة الصحيحة: ...", "الجواب: ..."
            if (trimmed.startsWith("الإجابة الصحيحة:") || trimmed.startsWith("الاجابة الصحيحة:") ||
                trimmed.startsWith("الإجابة:") || trimmed.startsWith("الاجابة:") ||
                trimmed.startsWith("الجواب:") || trimmed.startsWith("الحل:") ||
                trimmed.startsWith("Answer:") || trimmed.startsWith("Correct:")) {
                currentAnswer = trimmed.substringAfter(":").trim()
                continue
            }

            // Score declaration: "الدرجة: 1", "درجة: 2"
            if (trimmed.startsWith("الدرجة:") || trimmed.startsWith("الدرجه:") || trimmed.startsWith("العلامة:") || trimmed.startsWith("Points:")) {
                val pts = Regex("\\d+").find(trimmed)?.value?.toIntOrNull()
                if (pts != null) currentPoints = pts
                continue
            }

            // Otherwise, append to question text if active
            if (currentText.isNotBlank() && currentOptions.isEmpty()) {
                currentText += " $trimmed"
            } else if (currentText.isBlank()) {
                // If it looks like a question without explicit number
                if (trimmed.endsWith("؟") || trimmed.endsWith("?") || trimmed.startsWith("ما ") || trimmed.startsWith("اذكر ") || trimmed.startsWith("علل ")) {
                    commitCurrentQuestion()
                    currentText = trimmed
                }
            }
        }
        commitCurrentQuestion()

        val totalScore = questionsList.sumOf { it.points }.coerceAtLeast(1)
        return ParsedExamDraft(
            title = examTitle,
            subject = subject,
            grade = grade,
            durationMinutes = duration,
            maxScore = totalScore,
            questions = questionsList
        )
    }

    private fun mapTypeString(typeStr: String): QuestionType {
        val clean = typeStr.trim().lowercase()
        return when {
            clean.contains("اختيار") || clean.contains("متعدد") || clean.contains("multiple") || clean.contains("mcq") -> QuestionType.MULTIPLE_CHOICE
            clean.contains("صح") || clean.contains("خطأ") || clean.contains("صواب") || clean.contains("true") || clean.contains("boolean") -> QuestionType.TRUE_FALSE
            clean.contains("قصير") || clean.contains("short") || clean.contains("كلمة") -> QuestionType.SHORT_ANSWER
            clean.contains("مقال") || clean.contains("essay") || clean.contains("تعبير") || clean.contains("شرح") -> QuestionType.ESSAY
            else -> QuestionType.MULTIPLE_CHOICE
        }
    }

    private fun resolveAnswerLetter(answer: String, options: List<String>): String {
        val trimmed = answer.trim()
        if (options.isEmpty()) return trimmed

        val index = when (trimmed) {
            "أ", "1", "A", "a" -> 0
            "ب", "2", "B", "b" -> 1
            "ج", "3", "C", "c" -> 2
            "د", "4", "D", "d" -> 3
            else -> -1
        }
        return if (index in 0 until options.size) {
            options[index]
        } else {
            trimmed
        }
    }

    private fun extractTextFromPdfBytes(bytes: ByteArray): List<String> {
        val lines = mutableListOf<String>()
        val contentStr = String(bytes, Charsets.ISO_8859_1)

        // Simple text extraction from PDF BT ... ET blocks and parentheses strings (text)
        val btRegex = Regex("BT\\s*(.*?)\\s*ET", RegexOption.DOT_MATCHES_ALL)
        val tjRegex = Regex("\\((.*?)\\)\\s*(?:Tj|'|\")", RegexOption.DOT_MATCHES_ALL)
        val tjArrayRegex = Regex("\\[(.*?)\\]\\s*TJ", RegexOption.DOT_MATCHES_ALL)

        for (btMatch in btRegex.findAll(contentStr)) {
            val block = btMatch.groupValues[1]
            val blockLines = mutableListOf<String>()

            for (tj in tjRegex.findAll(block)) {
                val str = tj.groupValues[1].replace("\\(", "(").replace("\\)", ")")
                if (str.isNotBlank()) blockLines.add(str)
            }
            for (tjArr in tjArrayRegex.findAll(block)) {
                val arrContent = tjArr.groupValues[1]
                val subTj = tjRegex.findAll(arrContent).map { it.groupValues[1] }.joinToString("")
                if (subTj.isNotBlank()) blockLines.add(subTj)
            }

            if (blockLines.isNotEmpty()) {
                lines.add(blockLines.joinToString(" "))
            }
        }
        return lines.filter { it.isNotBlank() }
    }
}
