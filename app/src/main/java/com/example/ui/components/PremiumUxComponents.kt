package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.sync.SyncStatus
import com.example.presentation.AppContainer
import com.example.ui.theme.*

/**
 * Tactile feedback helper that respects the user's Haptics preference.
 */
class HapticPerformer(
    private val perform: (HapticFeedbackType) -> Unit
) {
    fun tap() {
        if (AppThemeManager.isHapticsEnabled) {
            perform(HapticFeedbackType.TextHandleMove)
        }
    }

    fun confirm() {
        if (AppThemeManager.isHapticsEnabled) {
            perform(HapticFeedbackType.LongPress)
        }
    }

    fun warning() {
        if (AppThemeManager.isHapticsEnabled) {
            perform(HapticFeedbackType.LongPress)
        }
    }
}

@Composable
fun rememberHapticPerformer(): HapticPerformer {
    val haptic = LocalHapticFeedback.current
    return remember(haptic) {
        HapticPerformer { type -> haptic.performHapticFeedback(type) }
    }
}

/**
 * Live Offline-First & Cloud Sync Status Banner.
 * Appears smoothly when offline, syncing, or holding pending local changes;
 * stays completely out of the way when online and fully synced.
 */
@Composable
fun LiveSyncStatusBanner(
    modifier: Modifier = Modifier
) {
    if (!AppContainer.isInitialized) return
    val syncState by AppContainer.syncManager.syncState.collectAsStateWithLifecycle()
    val isOnline by AppContainer.networkMonitor.isOnline.collectAsStateWithLifecycle()
    val haptic = rememberHapticPerformer()

    val showBanner = !isOnline ||
        syncState.status == SyncStatus.SYNCING ||
        syncState.status == SyncStatus.OFFLINE ||
        syncState.pendingCount > 0

    AnimatedVisibility(
        visible = showBanner,
        enter = fadeIn(tween(200)) + expandVertically(tween(220)),
        exit = fadeOut(tween(180)) + shrinkVertically(tween(200)),
        modifier = modifier
    ) {
        val (bgColor, accentColor, icon, message) = when {
            !isOnline || syncState.status == SyncStatus.OFFLINE -> Quadruple(
                WarningContainer,
                WarningAmber,
                Icons.Default.CloudOff,
                if (syncState.pendingCount > 0)
                    "وضع عدم الاتصال — يتم حفظ ${syncState.pendingCount} تعديل محلياً للمزامنة التلقائية"
                else
                    "وضع عدم الاتصال — التعديلات تُحفظ محلياً بأمان"
            )
            syncState.status == SyncStatus.SYNCING -> Quadruple(
                PrimaryContainerTeal,
                PrimaryTeal,
                Icons.Default.CloudSync,
                "جاري مزامنة البيانات مع السحابة..."
            )
            syncState.pendingCount > 0 -> Quadruple(
                InfoContainer,
                InfoBlue,
                Icons.Default.CloudSync,
                "يوجد ${syncState.pendingCount} عمليات بانتظار المزامنة — اضغط للمزامنة الآن"
            )
            else -> Quadruple(
                SuccessContainer,
                SuccessGreen,
                Icons.Default.CloudDone,
                "تمت المزامنة السحابية بنجاح"
            )
        }

        Surface(
            onClick = {
                if (isOnline) {
                    haptic.tap()
                    AppContainer.syncManager.triggerSync()
                }
            },
            shape = RoundedCornerShape(14.dp),
            color = bgColor,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .testTag("live_sync_status_banner")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (syncState.status == SyncStatus.SYNCING) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = accentColor
                    )
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = message,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (isOnline && syncState.status != SyncStatus.SYNCING) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "مزامنة الآن",
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

/**
 * Animated Shimmer Brush adapted automatically to Dark and Light themes.
 */
@Composable
fun rememberShimmerBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "shimmer_transition")
    val translateX by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )
    val base = SurfaceSubtle
    val highlight = if (AppThemeState.isDark) {
        Color(0xFF2B3B59)
    } else {
        Color(0xFFE2E8F0)
    }
    return Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(translateX, 0f),
        end = Offset(translateX + 260f, 180f)
    )
}

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp
) {
    val brush = rememberShimmerBrush()
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(brush)
    )
}

@Composable
fun ShimmerCardPlaceholder(
    modifier: Modifier = Modifier,
    height: Dp = 84.dp
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ShimmerBox(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape),
                cornerRadius = 22.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShimmerBox(modifier = Modifier.fillMaxWidth(0.62f).height(14.dp), cornerRadius = 6.dp)
                ShimmerBox(modifier = Modifier.fillMaxWidth(0.42f).height(10.dp), cornerRadius = 5.dp)
            }
            ShimmerBox(modifier = Modifier.width(56.dp).height(26.dp), cornerRadius = 50.dp)
        }
    }
}

@Composable
fun ShimmerListLoading(
    itemCount: Int = 5,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("shimmer_list_loading"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(itemCount) {
            ShimmerCardPlaceholder()
        }
    }
}
