package com.example.presentation.attendance

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.Student
import com.example.ui.theme.*
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs

/**
 * 📲 Smart QR / Digital Student ID Attendance & Instant WhatsApp Parent Alert Engine
 */
object SmartAttendanceHelper {

    /**
     * Builds & dispatches an official Arabic absence alert message to the student's parent via WhatsApp.
     */
    fun sendWhatsAppAbsenceAlert(
        context: Context,
        student: Student,
        dateFormatted: String,
        absenceSummary: String = ""
    ) {
        val guardianTitle = student.parentName.ifBlank { "ولي أمر الطالب ${student.name}" }
        val sectionName = student.classRoom.ifBlank { student.sectionDisplayName }
        val extraInfo = if (absenceSummary.isNotBlank()) "\n📌 ملاحظة المتابعة: $absenceSummary" else ""

        val message = buildString {
            appendLine("السلام عليكم ورحمة الله وبركاته")
            appendLine("المكرم / $guardianTitle حفظه الله")
            appendLine("────────────────────")
            appendLine("🔔 *إشعار متابعة المواظبة والحضور*")
            appendLine("نفيدكم بأن الابن الطالب: *${student.name}*")
            appendLine("القسم / الفصل: *$sectionName*")
            appendLine("التاريخ: *$dateFormatted*")
            appendLine("الحالة المسجلة اليوم: *غائب ❌*$extraInfo")
            appendLine("────────────────────")
            appendLine("نأمل منكم التكرم بإفادتنا عن سبب الغياب، شاكرين لكم حرصكم وتعاونكم الدائم في متابعة انتظام الابن.")
            appendLine("مع خالص التحية والتقدير،")
            appendLine("*الأستاذ أمجد المحمدي*")
        }

        try {
            val cleanPhone = student.phone.filter { it.isDigit() || it == '+' }
            if (cleanPhone.length >= 9) {
                val formattedPhone = when {
                    cleanPhone.startsWith("05") -> "966" + cleanPhone.drop(1)
                    cleanPhone.startsWith("+") -> cleanPhone.drop(1)
                    else -> cleanPhone
                }
                val uri = Uri.parse("https://api.whatsapp.com/send?phone=$formattedPhone&text=${Uri.encode(message)}")
                val directIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                try {
                    context.startActivity(directIntent)
                    return
                } catch (_: Exception) {
                    // Fallback to generic share below
                }
            }

            val whatsappIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                setPackage("com.whatsapp")
                putExtra(Intent.EXTRA_TEXT, message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(whatsappIntent)
            } catch (_: Exception) {
                val chooser = Intent.createChooser(
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "إشعار غياب الطالب ${student.name}")
                        putExtra(Intent.EXTRA_TEXT, message)
                    },
                    "إرسال إشعار الغياب لولي الأمر"
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
            }
        } catch (e: Exception) {
            Toast.makeText(context, "تعذر فتح تطبيق المراسلة", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Generates a sleek 920x560 Digital Student ID Card with an algorithmic QR Matrix.
     */
    fun generateStudentQrCardBitmap(student: Student): Bitmap {
        val width = 920
        val height = 560
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val isQuran = student.isQuranStudent
        val accentColor = if (isQuran) 0xFF10B981.toInt() else 0xFF00E5FF.toInt()

        // Background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(0xFF0B1120.toInt(), 0xFF151F34.toInt(), 0xFF0F172A.toInt()),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), 32f, 32f, bgPaint)

        // Outer Frame
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = accentColor
        }
        canvas.drawRoundRect(RectF(14f, 14f, width - 14f, height - 14f), 26f, 26f, borderPaint)

        // Top Header Banner
        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1E293B.toInt()
        }
        canvas.drawRoundRect(RectF(30f, 30f, width - 30f, 118f), 18f, 18f, bannerPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("بطاقة الهوية الرقمية والتحضير الذكي (QR ID)", width - 55f, 72f, titlePaint)

        val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("منصات الأستاذ أمجد المحمدي • ${student.sectionDisplayName}", width - 55f, 102f, subHeaderPaint)

        // Left Side: QR Matrix Box
        val qrBoxSize = 310f
        val qrLeft = 50f
        val qrTop = 155f
        val qrBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
        }
        canvas.drawRoundRect(RectF(qrLeft, qrTop, qrLeft + qrBoxSize, qrTop + qrBoxSize), 20f, 20f, qrBgPaint)

        val studentCode = student.studentNumber.ifBlank { student.id }
        drawDeterministicQrMatrix(
            canvas = canvas,
            seed = "${student.id}_$studentCode",
            left = qrLeft + 22f,
            top = qrTop + 22f,
            size = qrBoxSize - 44f
        )

        val codeCaptionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF94A3B8.toInt()
            textSize = 18f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("ID: $studentCode", qrLeft + qrBoxSize / 2f, qrTop + qrBoxSize + 34f, codeCaptionPaint)

        // Right Side: Student Details
        val rightX = width - 55f
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF94A3B8.toInt()
            textSize = 20f
            textAlign = Paint.Align.RIGHT
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }

        canvas.drawText("اسم الطالب:", rightX, 185f, labelPaint)
        canvas.drawText(student.name, rightX, 225f, valuePaint)

        canvas.drawText("الرقم الأكاديمي / كود التحضير:", rightX, 280f, labelPaint)
        val numPaint = Paint(valuePaint).apply {
            color = accentColor
            textSize = 28f
        }
        canvas.drawText(studentCode, rightX, 316f, numPaint)

        canvas.drawText("الفصل / الحلقة:", rightX, 370f, labelPaint)
        val classPaint = Paint(valuePaint).apply { textSize = 24f }
        canvas.drawText(student.classRoom.ifBlank { student.sectionDisplayName }, rightX, 405f, classPaint)

        canvas.drawText("حالة القيد:", rightX, 455f, labelPaint)
        val statusPaint = Paint(valuePaint).apply {
            color = 0xFF10B981.toInt()
            textSize = 22f
        }
        canvas.drawText("نشط ومعتمد للعام 1447/1448 هـ ✓", rightX, 488f, statusPaint)

        return bitmap
    }

    private fun drawDeterministicQrMatrix(
        canvas: Canvas,
        seed: String,
        left: Float,
        top: Float,
        size: Float
    ) {
        val gridCount = 21
        val cellSize = size / gridCount
        val darkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF0F172A.toInt()
            style = Paint.Style.FILL
        }

        fun isFinderPattern(r: Int, c: Int): Boolean {
            val inTopLeft = r in 0..6 && c in 0..6
            val inTopRight = r in 0..6 && c in (gridCount - 7) until gridCount
            val inBottomLeft = r in (gridCount - 7) until gridCount && c in 0..6
            return inTopLeft || inTopRight || inBottomLeft
        }

        fun shouldFillFinder(r: Int, c: Int): Boolean {
            val lr = when {
                r in 0..6 -> r
                r >= gridCount - 7 -> r - (gridCount - 7)
                else -> 0
            }
            val lc = when {
                c in 0..6 -> c
                c >= gridCount - 7 -> c - (gridCount - 7)
                else -> 0
            }
            return lr == 0 || lr == 6 || lc == 0 || lc == 6 || (lr in 2..4 && lc in 2..4)
        }

        val hashBase = abs(seed.hashCode())
        for (r in 0 until gridCount) {
            for (c in 0 until gridCount) {
                val fill = if (isFinderPattern(r, c)) {
                    shouldFillFinder(r, c)
                } else {
                    val v = abs((hashBase xor (r * 31 + c * 17) xor seed[(r + c) % seed.length].code))
                    v % 2 == 0
                }
                if (fill) {
                    val x = left + c * cellSize
                    val y = top + r * cellSize
                    canvas.drawRect(x, y, x + cellSize - 0.5f, y + cellSize - 0.5f, darkPaint)
                }
            }
        }
    }

    fun shareStudentQrCard(context: Context, student: Student) {
        try {
            val bitmap = generateStudentQrCardBitmap(student)
            val dir = File(context.cacheDir, "reports")
            if (!dir.exists()) dir.mkdirs()
            val safeName = student.name.replace(" ", "_")
            val file = File(dir, "بطاقة_الطالب_${safeName}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "بطاقة الهوية الرقمية والتحضير الذكي للطالب: ${student.name}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(intent, "مشاركة بطاقة QR للطالب").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        } catch (e: Exception) {
            Toast.makeText(context, "تعذر مشاركة البطاقة: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }
}

/**
 * 🪪 Smart QR / Academic ID Fast Check-In & Digital Card Dialog
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartQrAttendanceDialog(
    students: List<Student>,
    attendanceMap: Map<String, AttendanceStatus>,
    onMarkPresent: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var codeInput by remember { mutableStateOf("") }
    var lastCheckedInStudentName by remember { mutableStateOf<String?>(null) }

    fun handleCodeSubmit() {
        val query = codeInput.trim()
        if (query.isEmpty()) return
        val matched = students.firstOrNull { st ->
            st.studentNumber.equals(query, ignoreCase = true) ||
                    st.id.equals(query, ignoreCase = true) ||
                    st.name.contains(query, ignoreCase = true)
        }
        if (matched != null) {
            onMarkPresent(matched.id)
            lastCheckedInStudentName = matched.name
            codeInput = ""
            Toast.makeText(context, "تم تحضير الطالب: ${matched.name} ✅", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "لم يتم العثور على طالب بهذا الرقم أو الاسم", Toast.LENGTH_SHORT).show()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(PrimaryContainerTeal),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = PrimaryTeal)
                    }
                    Column {
                        Text(
                            text = "التحضير السريع بالبطاقة الذكية (QR)",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "أدخل الرقم الأكاديمي أو اضغط لتسجيل الحضور ومشاركة بطاقة QR",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = TextSecondary)
                }
            }

            // Instant Scanner / Code Input Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { codeInput = it },
                    placeholder = {
                        Text("أدخل الرقم الأكاديمي أو اسم الطالب...", fontSize = 13.sp, color = TextSecondary)
                    },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("smart_qr_code_input"),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { handleCodeSubmit() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryTeal,
                        unfocusedBorderColor = OutlineBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = BackgroundLight,
                        unfocusedContainerColor = BackgroundLight
                    ),
                    shape = RoundedCornerShape(12.dp)
                )

                Button(
                    onClick = { handleCodeSubmit() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryTeal,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                    modifier = Modifier.testTag("smart_qr_submit_btn")
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("تحضير", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }

            // Last checked-in banner
            lastCheckedInStudentName?.let { checkedName ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SuccessContainer,
                    border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Verified, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(18.dp))
                        Text(
                            text = "تم تسجيل حضور الطالب ($checkedName) بنجاح عبر البطاقة الذكية",
                            color = SuccessGreen,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // Students Digital Cards List
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(students, key = { it.id }) { student ->
                    val status = attendanceMap[student.id] ?: AttendanceStatus.PRESENT
                    val statusArabic = when (status) {
                        AttendanceStatus.PRESENT -> "حاضر"
                        AttendanceStatus.ABSENT -> "غائب"
                        AttendanceStatus.LATE -> "متأخر"
                        AttendanceStatus.EXCUSED -> "مستأذن"
                    }
                    val isPresent = status == AttendanceStatus.PRESENT
                    val code = student.studentNumber.ifBlank { student.id.takeLast(6) }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        border = BorderStroke(
                            1.dp,
                            if (isPresent) SuccessGreen.copy(alpha = 0.45f) else OutlineBorder
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(PrimaryContainerTeal),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.QrCode2,
                                        contentDescription = null,
                                        tint = PrimaryTeal,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                Column {
                                    Text(
                                        text = student.name,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "الكود: $code • $statusArabic",
                                        color = if (isPresent) SuccessGreen else SecondaryAmber,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        SmartAttendanceHelper.shareStudentQrCard(context, student)
                                    },
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(PrimaryContainerTeal)
                                ) {
                                    Icon(
                                        Icons.Default.Badge,
                                        contentDescription = "مشاركة بطاقة QR للطالب",
                                        tint = PrimaryTeal,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Button(
                                    onClick = {
                                        onMarkPresent(student.id)
                                        lastCheckedInStudentName = student.name
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isPresent) SuccessGreen else PrimaryTeal,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(50.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (isPresent) "حاضر ✓" else "تحضير الآن",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
