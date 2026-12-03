package com.example.presentation.reports

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.*
import com.example.util.CertificateAndParentCardExporter
import com.example.util.ParentAchievementCardData

/**
 * بوابة متابعة ولي الأمر السريعة + معاينة وإرسال بطاقة إنجاز الطالب الأسبوعية المصورة (PNG / PDF / طباعة)
 */
@Composable
fun ParentQuickFollowUpDialog(
    initialData: ParentAchievementCardData,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedPeriodLabel by remember(initialData) { mutableStateOf(initialData.periodLabel) }
    var teacherNoteText by remember(initialData) { mutableStateOf(initialData.teacherNote) }

    val activeData = remember(initialData, selectedPeriodLabel, teacherNoteText) {
        initialData.copy(
            periodLabel = selectedPeriodLabel,
            teacherNote = teacherNoteText
        )
    }

    val accentColor = if (activeData.isQuranStudent) SuccessGreen else PrimaryTeal
    val accentContainer = if (activeData.isQuranStudent) SuccessContainer else PrimaryContainerTeal
    val goldColor = SecondaryAmber

    val quickTemplates = remember(activeData.isQuranStudent) {
        if (activeData.isQuranStudent) {
            listOf(
                "🌟 نبارك لكم تميز الطالب والتزامه الرائع في الحفظ والمراجعة هذا الأسبوع.",
                "📖 مستوى طيب ومبشر، نأمل متابعة تثبيت السور المحفوظة في المنزل.",
                "🤝 نأمل حث الطالب على المبكرة للحلقة ومراجعة الورد اليومي بانتظام."
            )
        } else {
            listOf(
                "🌟 نبارك لكم تفوق الطالب وحصوله على درجات متميزة في الاختبارات والواجبات.",
                "📚 أداء جيد ومستقر، نأمل استمرار المتابعة المنزلية لتعزيز التفوق.",
                "🤝 نأمل متابعة تسليم الواجبات المدرسية في موعدها ومراجعة الدروس أولاً بأول."
            )
        }
    }

    val periodOptions = remember(initialData.periodLabel) {
        listOf(
            initialData.periodLabel,
            "الأسبوع الحالي",
            "أغسطس 2026",
            "تقرير نهاية الأسبوع"
        ).distinct()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .fillMaxHeight(0.90f)
                    .testTag("parent_quick_followup_dialog"),
                shape = RoundedCornerShape(24.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, OutlineBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    // 1. Header Bar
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
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(accentContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WorkspacePremium,
                                    contentDescription = null,
                                    tint = accentColor
                                )
                            }
                            Column {
                                Text(
                                    text = "بوابة متابعة ولي الأمر السريعة",
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = "بطاقة إنجاز الطالب المصورة (PNG) + تقرير PDF رسمي",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("btn_close_parent_followup_dialog")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "إغلاق",
                                tint = TextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Scrollable Body
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // 2. Period Selector Capsules (50dp)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            periodOptions.forEach { period ->
                                val isSelected = period == selectedPeriodLabel
                                Surface(
                                    modifier = Modifier.clickable { selectedPeriodLabel = period },
                                    shape = RoundedCornerShape(50.dp),
                                    color = if (isSelected) accentColor else SurfaceSubtle,
                                    border = if (isSelected) null else BorderStroke(1.dp, OutlineBorder)
                                ) {
                                    Text(
                                        text = period,
                                        color = if (isSelected) Color.White else TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        // 3. Live Visual Card Preview (Clean Academic White & Teal Bento Preview)
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = BackgroundLight),
                            border = BorderStroke(1.dp, OutlineBorder),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Top Brand Header with Official Amjad Logo
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(PrimaryTeal)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        modifier = Modifier.size(48.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, OutlineBorder)
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.ic_app_logo),
                                            contentDescription = "شعار الأستاذ أمجد المحمدي",
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(4.dp),
                                            contentScale = ContentScale.Fit
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "منصات الأستاذ أمجد المحمدي التعليمية",
                                            color = PrimaryContainerTeal,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "بطاقة إنجاز ومتابعة الطالب الرسمية",
                                            color = Color.White,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "الفترة: ${activeData.periodLabel} • ${activeData.issueDate}",
                                            color = Color.White.copy(alpha = 0.85f),
                                            fontSize = 10.5.sp
                                        )
                                    }
                                }

                                // Student Identity Banner
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = SurfaceWhite,
                                    border = BorderStroke(1.dp, OutlineBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = activeData.studentName,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp
                                            )
                                            Text(
                                                text = activeData.sectionName,
                                                color = accentColor,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = SecondaryContainerAmber,
                                            border = BorderStroke(1.dp, goldColor.copy(alpha = 0.4f))
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    text = "${activeData.overallScore.toInt()}%",
                                                    color = goldColor,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 15.sp
                                                )
                                                Text(
                                                    text = activeData.badgeTitle,
                                                    color = TextPrimary,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }

                                // 4 KPI Mini Grid
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MiniKpiCard(
                                        title = "نسبة المواظبة",
                                        value = "${activeData.attendanceRate.toInt()}%",
                                        sub = "حاضر: ${activeData.presentDays} | غياب: ${activeData.absentDays}",
                                        color = SuccessGreen,
                                        modifier = Modifier.weight(1f)
                                    )
                                    MiniKpiCard(
                                        title = activeData.primaryMetricTitle,
                                        value = activeData.primaryMetricValue,
                                        sub = "الإنجاز الأساسي",
                                        color = accentColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MiniKpiCard(
                                        title = activeData.secondaryMetricTitle,
                                        value = activeData.secondaryMetricValue,
                                        sub = "المتابعة والتثبيت",
                                        color = InfoBlue,
                                        modifier = Modifier.weight(1f)
                                    )
                                    MiniKpiCard(
                                        title = "التقدير العام",
                                        value = activeData.badgeTitle,
                                        sub = "مؤشر الأداء العام",
                                        color = goldColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                // Progress Bar
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "مؤشر الإنجاز العام للفترة",
                                            color = TextSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${(activeData.progressFraction * 100).toInt()}%",
                                            color = accentColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { activeData.progressFraction.coerceIn(0.05f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(50.dp)),
                                        color = accentColor,
                                        trackColor = SurfaceSubtle
                                    )
                                }

                                // Teacher Note Preview
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = PrimaryContainerTeal.copy(alpha = 0.45f),
                                    border = BorderStroke(1.dp, PrimaryTeal.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "✍️ رسالة وتوجيه الأستاذ أمجد لولي الأمر:",
                                            color = PrimaryTeal,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = activeData.teacherNote.ifBlank { "نشكر لكم متابعتكم الدائمة واهتمامكم بتحصيل ابنكم." },
                                            color = TextPrimary,
                                            fontSize = 12.sp,
                                            lineHeight = 18.sp
                                        )
                                    }
                                }
                            }
                        }

                        // 4. Customize Teacher Note & Quick Templates
                        Text(
                            text = "تخصيص رسالة المعلم لولي الأمر (قوالب سريعة):",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            quickTemplates.forEachIndexed { idx, template ->
                                AssistChip(
                                    onClick = { teacherNoteText = template },
                                    shape = RoundedCornerShape(50.dp),
                                    label = {
                                        Text(
                                            text = "قالب جاهز ${idx + 1}",
                                            fontSize = 11.sp,
                                            color = TextPrimary
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = goldColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = SurfaceSubtle
                                    ),
                                    border = BorderStroke(1.dp, OutlineBorder)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = teacherNoteText,
                            onValueChange = { teacherNoteText = it },
                            label = { Text("ملاحظة الأستاذ لولي الأمر") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_parent_card_teacher_note"),
                            minLines = 2,
                            maxLines = 3,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accentColor,
                                unfocusedBorderColor = OutlineBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedLabelColor = accentColor,
                                unfocusedLabelColor = TextSecondary
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // 5. Action Buttons Footer
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                CertificateAndParentCardExporter.shareParentAchievementCardImage(
                                    context = context,
                                    data = activeData,
                                    directToWhatsApp = true
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_parent_share_whatsapp_image"),
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Image,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "إرسال بطاقة الإنجاز مصورة (PNG) عبر واتساب",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    CertificateAndParentCardExporter.shareParentAchievementCardImage(
                                        context = context,
                                        data = activeData,
                                        directToWhatsApp = false
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("btn_parent_share_image"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, accentColor)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "مشاركة صورة",
                                    color = accentColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            }

                            Button(
                                onClick = {
                                    CertificateAndParentCardExporter.exportParentAchievementPdf(
                                        context = context,
                                        data = activeData
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("btn_parent_share_pdf"),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PictureAsPdf,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "تقرير PDF",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    CertificateAndParentCardExporter.printParentAchievementPdf(
                                        context = context,
                                        data = activeData
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("btn_parent_print_pdf"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, goldColor)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Print,
                                    contentDescription = null,
                                    tint = goldColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "طباعة",
                                    color = goldColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniKpiCard(
    title: String,
    value: String,
    sub: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                color = TextSecondary,
                fontSize = 10.sp,
                maxLines = 1
            )
            Text(
                text = value,
                color = color,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                maxLines = 1
            )
            Text(
                text = sub,
                color = TextSecondary,
                fontSize = 9.sp,
                maxLines = 1
            )
        }
    }
}
