package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.AccentPurple
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.OutlineBorder
import com.example.ui.theme.PrimaryContainerTeal
import com.example.ui.theme.PrimaryTeal
import com.example.ui.theme.SecondaryAmber
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SurfaceSubtle
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

/**
 * Clean Material 3 + Bento UI Design Tokens
 * Cards: 16.dp | Controls: 12.dp | Pills/Filters: 50.dp | Sheets: 24.dp
 * Outer Margin: 16.dp | Item Spacing: 12.dp
 */
object AppDesignTokens {
    val CardCornerRadius = 16.dp
    val ButtonCornerRadius = 12.dp
    val PillCornerRadius = 50.dp
    val SmallCornerRadius = 10.dp
    val SheetCornerRadius = 24.dp

    val ScreenPadding = 16.dp
    val ItemSpacing = 12.dp

    val CardBorderColor: Color get() = OutlineBorder
    val CardBackground: Color get() = SurfaceWhite
    val SurfaceDarkElevated: Color get() = SurfaceSubtle

    val EmeraldGreen: Color get() = SuccessGreen
    val AmberOrange: Color get() = SecondaryAmber
    val WarningOrange: Color get() = WarningAmber
    val RoseRed: Color get() = ErrorRed
    val CyanBlue: Color get() = PrimaryTeal
    val RoyalBlue: Color get() = InfoBlue
    val Purple: Color get() = AccentPurple
}

/**
 * Metric model for stats display
 */
data class StatMetric(
    val label: String,
    val value: String,
    val color: Color = AppDesignTokens.CyanBlue,
    val subLabel: String? = null
)

/**
 * 1. StatItem: Crisp Bento statistic tile with clean typographic contrast.
 */
@Composable
fun StatItem(
    label: String,
    value: String,
    color: Color = AppDesignTokens.CyanBlue,
    modifier: Modifier = Modifier,
    subLabel: String? = null
) {
    Column(
        modifier = modifier.padding(vertical = 4.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            softWrap = false,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!subLabel.isNullOrBlank()) {
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

/**
 * 2. StatisticsCard: Clean white Bento card with thin #E2E8F0 border and subtle inner metric strip.
 */
@Composable
fun StatisticsCard(
    title: String,
    metrics: List<StatMetric>,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    badgeText: String? = null,
    badgeColor: Color = AppDesignTokens.CyanBlue
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AppDesignTokens.CardCornerRadius),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (icon != null) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(badgeColor.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = badgeColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }

                if (!badgeText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(AppDesignTokens.PillCornerRadius),
                        color = badgeColor.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = badgeText,
                            color = badgeColor,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SurfaceSubtle,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    metrics.forEachIndexed { index, metric ->
                        if (index > 0) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(28.dp)
                                    .background(OutlineBorder)
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            StatItem(
                                label = metric.label,
                                value = metric.value,
                                color = metric.color,
                                subLabel = metric.subLabel,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 3. ReportCard: Clean Bento student report card with white surface, crisp border, and pill badges.
 */
@Composable
fun ReportCard(
    index: Int,
    studentName: String,
    sectionOrRingName: String,
    attendanceCount: Int,
    absentCount: Int,
    memorizationDaysCount: Int,
    revisionDaysCount: Int,
    attendanceRate: Double? = null,
    onViewReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AppDesignTokens.CardCornerRadius),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(PrimaryContainerTeal),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$index",
                            color = PrimaryTeal,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = studentName,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = sectionOrRingName.ifBlank { "حلقة ربيعة بن كعب الأسلمي" },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (attendanceRate != null) {
                    val badgeColor = when {
                        attendanceRate >= 90.0 -> SuccessGreen
                        attendanceRate >= 75.0 -> PrimaryTeal
                        else -> SecondaryAmber
                    }
                    Surface(
                        shape = RoundedCornerShape(AppDesignTokens.PillCornerRadius),
                        color = badgeColor.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = "${attendanceRate.toInt()}%",
                            color = badgeColor,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SurfaceSubtle,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        StatItem(
                            label = "الحضور",
                            value = "$attendanceCount",
                            color = SuccessGreen,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(24.dp)
                            .background(OutlineBorder)
                    )

                    Box(modifier = Modifier.weight(1f)) {
                        StatItem(
                            label = "الغياب",
                            value = "$absentCount",
                            color = ErrorRed,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(24.dp)
                            .background(OutlineBorder)
                    )

                    Box(modifier = Modifier.weight(1f)) {
                        StatItem(
                            label = "الحفظ",
                            value = "$memorizationDaysCount",
                            color = PrimaryTeal,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(24.dp)
                            .background(OutlineBorder)
                    )

                    Box(modifier = Modifier.weight(1f)) {
                        StatItem(
                            label = "المراجعة",
                            value = "$revisionDaysCount",
                            color = SecondaryAmber,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Button(
                onClick = onViewReport,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("view_student_report_btn_$index"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryContainerTeal,
                    contentColor = PrimaryTeal
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                shape = RoundedCornerShape(AppDesignTokens.ButtonCornerRadius),
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = null,
                        tint = PrimaryTeal,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "عرض التقرير",
                        color = PrimaryTeal,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * 4. SectionHeader: Clean, balanced title with optional count badge and action.
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    badgeCount: Int? = null,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )

            if (badgeCount != null) {
                Surface(
                    shape = RoundedCornerShape(AppDesignTokens.PillCornerRadius),
                    color = PrimaryContainerTeal
                ) {
                    Text(
                        text = "$badgeCount",
                        color = PrimaryTeal,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                    )
                }
            }
        }

        if (actionText != null && onActionClick != null) {
            TextButton(
                onClick = onActionClick,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = actionText,
                    color = PrimaryTeal,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
    if (!subtitle.isNullOrBlank()) {
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}

/**
 * 5. PrimaryAppButton: Clean Material 3 primary CTA button (12dp radius, zero heavy shadow).
 */
@Composable
fun PrimaryAppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    containerColor: Color = PrimaryTeal,
    contentColor: Color = Color.White
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
        enabled = enabled,
        shape = RoundedCornerShape(AppDesignTokens.ButtonCornerRadius),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 1.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/**
 * 6. SecondaryAppButton: Clean outlined companion button on white surface.
 */
@Composable
fun SecondaryAppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
        enabled = enabled,
        shape = RoundedCornerShape(AppDesignTokens.ButtonCornerRadius),
        border = BorderStroke(1.dp, OutlineBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = SurfaceWhite,
            contentColor = TextPrimary
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = PrimaryTeal,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/**
 * 7. CompactTodayFollowUpCard: Clean Bento progress card with Teal/Amber progress indicator.
 */
@Composable
fun CompactTodayFollowUpCard(
    followedCount: Int,
    totalStudents: Int,
    onOpenFollowUp: () -> Unit,
    modifier: Modifier = Modifier,
    sectionName: String = "حلقة ربيعة بن كعب"
) {
    val percentage = if (totalStudents > 0) ((followedCount.toFloat() / totalStudents) * 100).toInt() else 0
    val progress = if (totalStudents > 0) (followedCount.toFloat() / totalStudents) else 0f

    val accentColor = when {
        percentage >= 80 -> SuccessGreen
        percentage >= 40 -> PrimaryTeal
        else -> SecondaryAmber
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AppDesignTokens.CardCornerRadius),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accentColor.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.FactCheck,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column {
                        Text(
                            text = "متابعة اليوم المباشرة",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = sectionName,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(AppDesignTokens.PillCornerRadius),
                    color = accentColor.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "$followedCount / $totalStudents",
                        color = accentColor,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50.dp)),
                    color = accentColor,
                    trackColor = SurfaceSubtle
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "نسبة الإنجاز: $percentage%",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Text(
                        text = if (percentage == 100) "اكتملت المتابعة لجميع الطلاب" else "${(totalStudents - followedCount).coerceAtLeast(0)} متبقين",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (percentage == 100) SuccessGreen else TextSecondary
                    )
                }
            }

            Button(
                onClick = onOpenFollowUp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("open_daily_followup_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryTeal,
                    contentColor = Color.White
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                shape = RoundedCornerShape(AppDesignTokens.ButtonCornerRadius)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.EditCalendar,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "فتح متابعة اليوم وتسجيل الحضور والحفظ",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }
        }
    }
}

/**
 * 8. NotificationCard: Clean white Bento notification card with semantic badge capsules.
 */
@Composable
fun NotificationCard(
    title: String,
    body: String,
    time: String,
    date: String,
    icon: ImageVector,
    iconColor: Color,
    categoryLabel: String,
    isUnread: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    sender: String? = null,
    priorityLabel: String? = null,
    isPriority: Boolean = false,
    studentName: String? = null,
    actionButtonText: String? = null,
    onActionButtonClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppDesignTokens.CardCornerRadius))
            .clickable(onClick = onClick)
            .testTag("notification_card"),
        shape = RoundedCornerShape(AppDesignTokens.CardCornerRadius),
        color = if (isUnread) SurfaceWhite else BackgroundLight,
        border = BorderStroke(
            1.dp,
            if (isUnread) PrimaryTeal.copy(alpha = 0.35f) else OutlineBorder
        ),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(iconColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = title.ifBlank { "إشعار جديد" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (isUnread) FontWeight.Bold else FontWeight.SemiBold,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (isUnread) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(PrimaryTeal)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(AppDesignTokens.PillCornerRadius),
                            color = iconColor.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = categoryLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = iconColor,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }

                        if (isPriority && !priorityLabel.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(AppDesignTokens.PillCornerRadius),
                                color = ErrorRed.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = priorityLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ErrorRed,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }

                        if (!studentName.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(AppDesignTokens.PillCornerRadius),
                                color = PrimaryContainerTeal
                            ) {
                                Text(
                                    text = studentName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PrimaryTeal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "حذف الإشعار",
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = sender?.ifBlank { "النظام" } ?: "النظام",
                    style = MaterialTheme.typography.labelMedium,
                    color = PrimaryTeal
                )
                Text(
                    text = "$time • $date",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }

            if (actionButtonText != null && onActionButtonClick != null) {
                HorizontalDivider(color = OutlineBorder, modifier = Modifier.padding(top = 4.dp))
                TextButton(
                    onClick = onActionButtonClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = actionButtonText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryTeal
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            tint = PrimaryTeal,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * 9. Unified Official Report Dialog — Clean light Material 3 surface.
 */
@Composable
fun UnifiedReportDialog(
    title: String,
    studentName: String,
    sectionName: String,
    period: String,
    metrics: List<StatMetric>,
    onDismiss: () -> Unit,
    onShare: (() -> Unit)? = null,
    onExportPdf: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .fillMaxHeight(0.92f),
                shape = RoundedCornerShape(24.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, OutlineBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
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
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    tint = PrimaryTeal,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "$studentName • $sectionName • $period",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "إغلاق",
                                tint = TextSecondary
                            )
                        }
                    }

                    if (metrics.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceSubtle,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                metrics.forEachIndexed { index, metric ->
                                    if (index > 0) {
                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .height(26.dp)
                                                .background(OutlineBorder)
                                        )
                                    }
                                    Box(modifier = Modifier.weight(1f)) {
                                        StatItem(
                                            label = metric.label,
                                            value = metric.value,
                                            color = metric.color,
                                            subLabel = metric.subLabel,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        content()
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onExportPdf != null) {
                            Button(
                                onClick = onExportPdf,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PrimaryTeal,
                                    contentColor = Color.White
                                ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                shape = RoundedCornerShape(AppDesignTokens.ButtonCornerRadius)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PictureAsPdf,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تصدير PDF", style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        if (onShare != null) {
                            OutlinedButton(
                                onClick = onShare,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp),
                                border = BorderStroke(1.dp, PrimaryTeal),
                                shape = RoundedCornerShape(AppDesignTokens.ButtonCornerRadius),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryTeal)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("مشاركة", style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(0.7f)
                                .height(46.dp),
                            border = BorderStroke(1.dp, OutlineBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                            shape = RoundedCornerShape(AppDesignTokens.ButtonCornerRadius)
                        ) {
                            Text("إغلاق", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Data class representing an item in the unified Bottom Navigation Bar.
 */
data class AppNavItem(
    val id: String,
    val title: String,
    val icon: ImageVector,
    val testTag: String = ""
)

/**
 * Clean Material 3 + Bento UI Bottom Navigation Bar:
 * Pure white surface (#FFFFFF), crisp 1dp top border (#E2E8F0),
 * capsule PrimaryContainer (#CCFBF1) active pill, #0F766E active icon/label, #64748B inactive.
 */
@Composable
fun AppBottomNavigationBar(
    items: List<AppNavItem>,
    selectedId: String,
    onItemSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isCompactMode = items.size > 5
    val isSevenItems = items.size >= 7
    val iconSize = if (isSevenItems) 20.dp else if (isCompactMode) 21.dp else 23.dp
    val fontSize = if (isSevenItems) 9.5.sp else if (isCompactMode) 10.5.sp else 11.5.sp
    val barHeight = if (isSevenItems) 64.dp else 68.dp

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars),
        color = SurfaceWhite,
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.dp, color = OutlineBorder)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                var lastClickTime by remember { mutableLongStateOf(0L) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(barHeight)
                        .padding(horizontal = if (isSevenItems) 4.dp else 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEach { item ->
                        val isSelected = item.id == selectedId
                        val targetContentColor = if (isSelected) PrimaryTeal else TextSecondary
                        val animatedContentColor by androidx.compose.animation.animateColorAsState(
                            targetValue = targetContentColor,
                            animationSpec = androidx.compose.animation.core.tween(durationMillis = 180),
                            label = "nav_content_color"
                        )
                        val animatedPillColor by androidx.compose.animation.animateColorAsState(
                            targetValue = if (isSelected) PrimaryContainerTeal else Color.Transparent,
                            animationSpec = androidx.compose.animation.core.tween(durationMillis = 180),
                            label = "nav_pill_color"
                        )
                        val interactionSource = remember { MutableInteractionSource() }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null
                                ) {
                                    if (isSelected) return@clickable
                                    val now = System.currentTimeMillis()
                                    if (now - lastClickTime < 80L) return@clickable
                                    lastClickTime = now
                                    onItemSelected(item.id)
                                }
                                .padding(vertical = 6.dp)
                                .then(if (item.testTag.isNotBlank()) Modifier.testTag(item.testTag) else Modifier),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50.dp))
                                    .background(animatedPillColor)
                                    .padding(horizontal = if (isSevenItems) 8.dp else 14.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.title,
                                    tint = animatedContentColor,
                                    modifier = Modifier.size(iconSize)
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = item.title,
                                fontSize = fontSize,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = animatedContentColor,
                                letterSpacing = if (isSevenItems) (-0.3).sp else 0.sp,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact Bento Action Card for Dashboard sections.
 */
@Composable
fun CompactActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    actionLabel: String = "عرض التفاصيل",
    testTag: String = ""
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(AppDesignTokens.CardCornerRadius),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder),
        shadowElevation = 0.dp,
        modifier = modifier
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}
