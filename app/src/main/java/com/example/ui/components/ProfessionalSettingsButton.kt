package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.OutlineBorder
import com.example.ui.theme.PrimaryContainerTeal
import com.example.ui.theme.PrimaryTeal
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextPrimary

@Composable
fun ProfessionalSettingsButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    shape: Shape = RoundedCornerShape(12.dp),
    icon: ImageVector = Icons.Default.Settings,
    contentDescription: String = "الإعدادات",
    testTag: String = "btn_professional_settings",
    containerColor: Color = SurfaceWhite,
    borderColor: Color = OutlineBorder,
    activeBorderColor: Color = PrimaryTeal,
    iconColor: Color = TextPrimary
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var targetRotation by remember { mutableFloatStateOf(0f) }

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "settings_btn_scale"
    )

    val animatedRotation by animateFloatAsState(
        targetValue = targetRotation,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "settings_btn_rotation"
    )

    val currentBorderColor by animateColorAsState(
        targetValue = if (isPressed) activeBorderColor else borderColor,
        animationSpec = tween(durationMillis = 180),
        label = "settings_btn_border"
    )

    val currentBgColor by animateColorAsState(
        targetValue = if (isPressed) PrimaryContainerTeal else containerColor,
        animationSpec = tween(durationMillis = 180),
        label = "settings_btn_bg"
    )

    Surface(
        shape = shape,
        color = currentBgColor,
        border = BorderStroke(1.dp, currentBorderColor),
        shadowElevation = 0.dp,
        modifier = modifier
            .size(size)
            .scale(scale)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                targetRotation += 60f
                onClick()
            }
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(size)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (isPressed) PrimaryTeal else iconColor,
                modifier = Modifier
                    .size(iconSize)
                    .rotate(animatedRotation)
            )
        }
    }
}
