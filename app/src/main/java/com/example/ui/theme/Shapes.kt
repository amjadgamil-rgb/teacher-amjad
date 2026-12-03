package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Clean Material 3 + Bento UI Shape System
 * - Cards: 16.dp
 * - Buttons & Inputs: 12.dp
 * - Filter Chips / Quick Status Pills: 50.dp (PillShape)
 * - ModalBottomSheet: 24.dp top corners (BottomSheetShape)
 */
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),   // Buttons & TextFields
    medium = RoundedCornerShape(16.dp),  // Bento Cards
    large = RoundedCornerShape(24.dp),   // Bottom Sheets & Dialogs
    extraLarge = RoundedCornerShape(50.dp) // Capsule Pills & Filter Chips
)

val BentoCardShape = RoundedCornerShape(16.dp)
val ControlShape = RoundedCornerShape(12.dp)
val CapsuleShape = RoundedCornerShape(50.dp)
val BottomSheetTopShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
