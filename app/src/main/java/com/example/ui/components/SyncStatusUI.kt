package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.SyncQueueEntity
import com.example.data.sync.SyncManager
import com.example.data.sync.SyncState
import com.example.data.sync.SyncStatus
import com.example.presentation.AppContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.flow.flowOf
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SyncStatusChip(
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    if (!AppContainer.isInitialized) {
        return
    }
    val syncState by AppContainer.syncManager.syncState.collectAsState()

    val (bg, contentColor, icon, label) = when {
        !syncState.isOnline -> {
            Tuple4(
                Color(0xFFE65100).copy(alpha = 0.12f),
                Color(0xFFE65100),
                Icons.Default.CloudOff,
                if (syncState.pendingCount > 0) "غير متصل (${syncState.pendingCount})" else "بدون إنترنت"
            )
        }
        syncState.status == SyncStatus.SYNCING -> {
            Tuple4(
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                MaterialTheme.colorScheme.primary,
                Icons.Default.Sync,
                "تتم المزامنة..."
            )
        }
        syncState.pendingCount > 0 -> {
            Tuple4(
                WarningAmber.copy(alpha = 0.15f),
                Color(0xFFB45309),
                Icons.Default.CloudQueue,
                "معلق (${syncState.pendingCount})"
            )
        }
        syncState.status == SyncStatus.ERROR -> {
            Tuple4(
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                MaterialTheme.colorScheme.error,
                Icons.Default.SyncProblem,
                "خطأ مزامنة"
            )
        }
        else -> {
            Tuple4(
                SuccessGreen.copy(alpha = 0.12f),
                SuccessGreen,
                Icons.Default.CloudDone,
                "متصل ومزامن"
            )
        }
    }

    val rotation = rememberInfiniteTransition(label = "sync_spin")
    val angle by rotation.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin_angle"
    )

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("sync_status_chip"),
        color = bg,
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, contentColor.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier
                    .size(16.dp)
                    .then(if (syncState.status == SyncStatus.SYNCING) Modifier.rotate(angle) else Modifier)
            )
            Text(
                text = label,
                color = contentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

private data class Tuple4<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncStatusBottomSheet(
    onDismissRequest: () -> Unit
) {
    if (!AppContainer.isInitialized) {
        return
    }
    val syncManager = AppContainer.syncManager
    val syncState by syncManager.syncState.collectAsState()
    val pendingOps by (AppContainer.database.syncQueueDao().getPendingOperations()).collectAsState(initial = emptyList())

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (syncState.isOnline) SuccessGreen.copy(alpha = 0.15f)
                                else Color(0xFFE65100).copy(alpha = 0.15f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (syncState.isOnline) Icons.Default.Wifi else Icons.Default.WifiOff,
                            contentDescription = null,
                            tint = if (syncState.isOnline) SuccessGreen else Color(0xFFE65100),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "حالة الاتصال والمزامنة",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (syncState.isOnline) "متصل بالإنترنت (Offline-First نشط)" else "وضع غير متصل (الحفظ المحلي نشط)",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            HorizontalDivider()

            // Status Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "حالة المزامنة السحابية:",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = when (syncState.status) {
                                SyncStatus.SYNCING -> "🔄 جارية الآن..."
                                SyncStatus.OFFLINE -> "🔴 بانتظار عودة الاتصال"
                                SyncStatus.ERROR -> "⚠️ تعذر رفع بعض العمليات"
                                else -> if (syncState.pendingCount == 0) "✅ تم المزامنة بنجاح" else "⏳ عمليات معلقة (${syncState.pendingCount})"
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (syncState.status == SyncStatus.ERROR) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "العمليات المعلقة في الانتظار:",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${syncState.pendingCount} عملية",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (syncState.pendingCount > 0) WarningAmber else SuccessGreen
                        )
                    }

                    if (syncState.lastSyncedAt != null) {
                        val sdf = SimpleDateFormat("yyyy/MM/dd - hh:mm a", Locale.getDefault())
                        val timeStr = sdf.format(Date(syncState.lastSyncedAt!!))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "آخر مزامنة ناجحة:",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = timeStr,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (!syncState.lastError.isNullOrBlank()) {
                        Text(
                            text = "تنبيه: ${syncState.lastError}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Information note
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "نظام Offline-First يضمن حفظ جميع بيانات الحضور والطلاب والتسميع محلياً فوراً وبدون تأخير، وستتم المزامنة تلقائياً مع Firebase عند توفر الإنترنت دون فقدان أي بيانات.",
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Pending Queue Items (if any)
            if (pendingOps.isNotEmpty()) {
                Text(
                    text = "قائمة العمليات قيد المزامنة:",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 160.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(pendingOps) { item ->
                        PendingOpItem(item)
                    }
                }
            }

            // Action Buttons
            Button(
                onClick = { syncManager.triggerSync() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sync_now_button"),
                shape = RoundedCornerShape(12.dp),
                enabled = syncState.status != SyncStatus.SYNCING && syncState.isOnline
            ) {
                if (syncState.status == SyncStatus.SYNCING) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("تتم المزامنة الآن...")
                } else {
                    Icon(Icons.Default.Sync, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (syncState.pendingCount > 0) "إعادة المحاولة والمزامنة الآن" else "مزامنة البيانات الآن")
                }
            }
        }
    }
}

@Composable
private fun PendingOpItem(item: SyncQueueEntity) {
    val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    val timeStr = timeFormat.format(Date(item.timestamp))

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        border = androidx.compose.foundation.BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = when (item.entityType) {
                        "ATTENDANCE_BATCH" -> Icons.Default.FactCheck
                        "STUDENT" -> Icons.Default.Person
                        "QURAN_RECITATION" -> Icons.Default.RecordVoiceOver
                        "ASSIGNMENT" -> Icons.Default.Assignment
                        "EXAM" -> Icons.Default.Quiz
                        else -> Icons.Default.PendingActions
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = item.description.ifBlank { "${item.entityType} - ${item.operation}" },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "التوقيت: $timeStr | الحالة: ${item.status}",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (item.retryCount > 0) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = WarningAmber.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = "محاولة ${item.retryCount}",
                        fontSize = 10.sp,
                        color = Color(0xFFB45309),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
