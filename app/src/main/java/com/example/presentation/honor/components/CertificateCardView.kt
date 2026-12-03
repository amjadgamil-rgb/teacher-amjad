package com.example.presentation.honor.components

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.StudentCertificate

@Composable
fun CertificateCardView(
    certificate: StudentCertificate,
    modifier: Modifier = Modifier,
    showActions: Boolean = true,
    onDeleteClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val theme = certificate.frameTheme

    val primaryColor = Color(theme.primaryColorHex)
    val secondaryColor = Color(theme.secondaryColorHex)
    val borderColor = Color(theme.borderColorHex)
    val ribbonColor = Color(theme.ribbonColorHex)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(16.dp, RoundedCornerShape(22.dp))
            .testTag("certificate_card_${certificate.id}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0A101F)),
        border = BorderStroke(
            width = 2.5.dp,
            brush = Brush.linearGradient(
                colors = listOf(borderColor, primaryColor, ribbonColor, borderColor)
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            // Ornate Inner Royal Frame with Geometric Corner Flourishes
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF131F38),
                                Color(0xFF0B1222),
                                Color(0xFF101A30)
                            )
                        )
                    )
                    .border(
                        width = 1.2.dp,
                        color = primaryColor.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(18.dp)
                    )
            ) {
                // Subtle Architectural Corner Ornaments & Radial Glow Watermark
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height
                    val cornerLen = 28.dp.toPx()
                    val inset = 10.dp.toPx()
                    val strokeW = 2.dp.toPx()

                    // Soft radial aura at top center
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(primaryColor.copy(alpha = 0.14f), Color.Transparent),
                            center = Offset(w / 2f, 70.dp.toPx()),
                            radius = w * 0.48f
                        ),
                        radius = w * 0.48f,
                        center = Offset(w / 2f, 70.dp.toPx())
                    )

                    // Top-Left Corner Bracket
                    drawLine(primaryColor, Offset(inset, inset), Offset(inset + cornerLen, inset), strokeW)
                    drawLine(primaryColor, Offset(inset, inset), Offset(inset, inset + cornerLen), strokeW)
                    drawCircle(primaryColor, radius = 3.5.dp.toPx(), center = Offset(inset + 5.dp.toPx(), inset + 5.dp.toPx()))

                    // Top-Right Corner Bracket
                    drawLine(primaryColor, Offset(w - inset, inset), Offset(w - inset - cornerLen, inset), strokeW)
                    drawLine(primaryColor, Offset(w - inset, inset), Offset(w - inset, inset + cornerLen), strokeW)
                    drawCircle(primaryColor, radius = 3.5.dp.toPx(), center = Offset(w - inset - 5.dp.toPx(), inset + 5.dp.toPx()))

                    // Bottom-Left Corner Bracket
                    drawLine(primaryColor, Offset(inset, h - inset), Offset(inset + cornerLen, h - inset), strokeW)
                    drawLine(primaryColor, Offset(inset, h - inset), Offset(inset, h - inset - cornerLen), strokeW)
                    drawCircle(primaryColor, radius = 3.5.dp.toPx(), center = Offset(inset + 5.dp.toPx(), h - inset - 5.dp.toPx()))

                    // Bottom-Right Corner Bracket
                    drawLine(primaryColor, Offset(w - inset, h - inset), Offset(w - inset - cornerLen, h - inset), strokeW)
                    drawLine(primaryColor, Offset(w - inset, h - inset), Offset(w - inset, h - inset - cornerLen), strokeW)
                    drawCircle(primaryColor, radius = 3.5.dp.toPx(), center = Offset(w - inset - 5.dp.toPx(), h - inset - 5.dp.toPx()))
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // 1. Top Official Header: Institution Info + Official Amjad Brand Logo + Basmala
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Right side (in RTL): Platform & Section
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Text(
                                text = "منصات الأستاذ أمجد المحمدي",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = primaryColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = certificate.sectionName.ifBlank { "حلقة ربيعة بن كعب الأسلمي" },
                                fontSize = 9.5.sp,
                                color = Color(0xFFCBD5E1),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Center: Official Amjad Logo Crest
                        Surface(
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .size(58.dp)
                                .shadow(8.dp, RoundedCornerShape(15.dp)),
                            shape = RoundedCornerShape(15.dp),
                            color = Color.White,
                            border = BorderStroke(2.dp, primaryColor)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_app_logo),
                                    contentDescription = "شعار الأستاذ أمجد المحمدي",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Fit
                                )
                            }
                        }

                        // Left side (in RTL): Certificate Serial & Academic Stamp
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = primaryColor.copy(alpha = 0.14f),
                                border = BorderStroke(0.8.dp, primaryColor.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "وثيقة شرفية معتمدة",
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "رقم: #${certificate.id.takeLast(5).uppercase()}",
                                fontSize = 9.sp,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Basmala with decorative side lines
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .height(1.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color.Transparent, primaryColor.copy(alpha = 0.7f))
                                    )
                                )
                        )
                        Text(
                            text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryColor,
                            textAlign = TextAlign.Center
                        )
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .height(1.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(primaryColor.copy(alpha = 0.7f), Color.Transparent)
                                    )
                                )
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // 2. Certificate Main Title & Medallion Ribbon
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "✦",
                            fontSize = 14.sp,
                            color = primaryColor
                        )
                        Text(
                            text = certificate.title,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "✦",
                            fontSize = 14.sp,
                            color = primaryColor
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Badge Title Royal Ribbon
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = primaryColor.copy(alpha = 0.18f),
                        border = BorderStroke(1.2.dp, primaryColor)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(text = certificate.certificateType.iconEmoji, fontSize = 14.sp)
                            Text(
                                text = certificate.badgeTitle,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = primaryColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 3. Intro Line
                    Text(
                        text = "يسرّ إدارة المنصة أن تمنح هذه الشهادة بكل فخر واعتزاز إلى الطالب المتميز:",
                        fontSize = 11.5.sp,
                        color = Color(0xFFCBD5E1),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // 4. Student Name in Highlighted Royal Plaque
                    Surface(
                        modifier = Modifier.fillMaxWidth(0.95f),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF16223B),
                        border = BorderStroke(
                            width = 1.5.dp,
                            brush = Brush.horizontalGradient(
                                listOf(ribbonColor, primaryColor, secondaryColor, primaryColor, ribbonColor)
                            )
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp, horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Decorative Gold Star Left
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = primaryColor.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp)
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = certificate.studentName,
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (certificate.studentNumber.isNotBlank()) {
                                        "الرقم الأكاديمي: ${certificate.studentNumber} • ${certificate.sectionName}"
                                    } else {
                                        certificate.sectionName
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = primaryColor,
                                    textAlign = TextAlign.Center
                                )
                            }

                            // Decorative Gold Star Right
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = primaryColor.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 5. Appreciation Text Box
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF080D1A).copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, Color(0xFF1E293B))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "❝ ${certificate.appreciationText} ❞",
                                fontSize = 12.5.sp,
                                lineHeight = 20.sp,
                                color = Color(0xFFF1F5F9),
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center
                            )

                            if (certificate.rankOrScoreNote.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = primaryColor.copy(alpha = 0.14f),
                                    border = BorderStroke(0.8.dp, primaryColor.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = "★ ${certificate.rankOrScoreNote} ★",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = primaryColor,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Ornamental Divider
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .height(1.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        borderColor.copy(alpha = 0.6f),
                                        primaryColor,
                                        borderColor.copy(alpha = 0.6f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // 6. Official Signatures, Logo Seal & Date Footer
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Date column
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Text(
                                text = "تاريخ الإصدار",
                                fontSize = 9.5.sp,
                                color = Color(0xFF94A3B8)
                            )
                            Text(
                                text = certificate.issueDate,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }

                        // Official Verified Seal with Mini Brand Emblem
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = primaryColor.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, primaryColor)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .padding(1.5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_app_logo),
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Fit
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = "ختم الاعتماد",
                                    tint = primaryColor,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "ختم الاعتماد الرسمي",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = primaryColor
                                )
                            }
                        }

                        // Teacher Signature column
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = certificate.teacherTitle,
                                fontSize = 9.5.sp,
                                color = Color(0xFF94A3B8),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "✍️ ${certificate.teacherName}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = primaryColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Optional Actions Bar (PDF / Image / Print / Share / Copy / Delete)
            if (showActions) {
                Spacer(modifier = Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Row 1: Official PDF + High-Res Image + Print
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Export & Share Official Landscape PDF
                        Button(
                            onClick = {
                                com.example.util.CertificateAndParentCardExporter.exportCertificatePdf(
                                    context = context,
                                    cert = certificate
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_pdf_certificate_${certificate.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = "تصدير PDF",
                                tint = Color.Black,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "شهادة PDF",
                                fontWeight = FontWeight.Bold,
                                color = Color.Black,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }

                        // Share as High-Res Image (PNG)
                        Button(
                            onClick = {
                                com.example.util.CertificateAndParentCardExporter.shareCertificateAsImage(
                                    context = context,
                                    cert = certificate
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059B9A)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_image_certificate_${certificate.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Image,
                                contentDescription = "مشاركة صورة الشهادة",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "صورة الشهادة",
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }

                        // Direct Print
                        OutlinedButton(
                            onClick = {
                                com.example.util.CertificateAndParentCardExporter.printCertificatePdf(
                                    context = context,
                                    cert = certificate
                                )
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryColor),
                            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("btn_print_certificate_${certificate.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Print,
                                contentDescription = "طباعة الشهادة",
                                tint = primaryColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "طباعة",
                                fontWeight = FontWeight.Bold,
                                color = primaryColor,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                    }

                    // Row 2: Share Text / Copy / Delete
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                shareCertificate(context, certificate)
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = BorderStroke(1.dp, Color(0xFF334155)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_share_certificate_${certificate.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "مشاركة نص الشهادة",
                                tint = Color(0xFFCBD5E1),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "مشاركة نصية",
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFCBD5E1),
                                fontSize = 11.sp
                            )
                        }

                        // Copy Text
                        OutlinedButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(certificateTextForClipboard(certificate)))
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = BorderStroke(1.dp, Color(0xFF334155)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("btn_copy_certificate_${certificate.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "نسخ نص الشهادة",
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        // Delete (if provided)
                        if (onDeleteClick != null) {
                            IconButton(
                                onClick = onDeleteClick,
                                modifier = Modifier.testTag("btn_delete_certificate_${certificate.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "حذف الشهادة",
                                    tint = Color(0xFFEF4444)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun shareCertificate(context: Context, cert: StudentCertificate) {
    try {
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, certificateTextForClipboard(cert))
            type = "text/plain"
        }
        val shareIntent = Intent.createChooser(sendIntent, "مشاركة شهادة التقدير للطالب ${cert.studentName}")
        context.startActivity(shareIntent)
    } catch (e: Exception) {
        // Fallback
    }
}

private fun certificateTextForClipboard(cert: StudentCertificate): String {
    return """
        📜 ${cert.title}
        ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
        🏅 ${cert.badgeTitle}
        
        تُمنح هذه الشهادة بكل فخر واعتزاز إلى الطالب:
        👤 ${cert.studentName} (${cert.studentNumber})
        🏫 القسم: ${cert.sectionName}
        📊 التقدير: ${cert.rankOrScoreNote}
        
        📝 نص التكريم:
        "${cert.appreciationText}"
        
        📅 التاريخ: ${cert.issueDate}
        ✍️ المعلم: ${cert.teacherName} (${cert.teacherTitle})
        ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
        🎓 منصات الأستاذ أمجد المحمدي التعليمية
    """.trimIndent()
}
