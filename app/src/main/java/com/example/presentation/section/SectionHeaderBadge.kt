package com.example.presentation.section

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.section.EducationalSection
import com.example.domain.section.EducationalSectionManager
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen

/**
 * A prominent, interactive section header switcher badge for the Teacher screens.
 * Shows currently active educational section and lets teacher tap to toggle or select section.
 */
@Composable
fun SectionHeaderBadge(
    currentSection: EducationalSection,
    onSwitchSection: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isQuran = currentSection == EducationalSection.QURAN
    val accentColor = if (isQuran) NeonGreen else NeonCyan
    val title = if (isQuran) "📖 حلقة ربيعة بن كعب الأسلمي" else "🏫 المدرسة الحكومية"

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .clickable { onSwitchSection() }
            .testTag("section_header_badge"),
        color = accentColor.copy(alpha = 0.12f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(accentColor.copy(alpha = 0.2f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Icon(
                    Icons.Default.SwapHoriz,
                    contentDescription = "تبديل القسم",
                    tint = accentColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "تبديل القسم",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = accentColor,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
