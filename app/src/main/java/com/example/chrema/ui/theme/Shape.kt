package com.example.chrema.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val ChremaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    largeIncreased = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
    extraLargeIncreased = RoundedCornerShape(36.dp),
    extraExtraLarge = RoundedCornerShape(48.dp),
)

object ChremaTileShapes {
    val ConnectedLeft: Shape = RoundedCornerShape(
        topStart = 18.dp,
        bottomStart = 18.dp,
        topEnd = 6.dp,
        bottomEnd = 6.dp,
    )
    val ConnectedMiddle: Shape = RoundedCornerShape(6.dp)
    val ConnectedRight: Shape = RoundedCornerShape(
        topStart = 6.dp,
        bottomStart = 6.dp,
        topEnd = 18.dp,
        bottomEnd = 18.dp,
    )
    val CashFlowExpense: Shape = RoundedCornerShape(
        topStart = 24.dp,
        topEnd = 8.dp,
        bottomStart = 8.dp,
        bottomEnd = 8.dp,
    )
    val CashFlowIncome: Shape = RoundedCornerShape(
        topStart = 8.dp,
        topEnd = 24.dp,
        bottomStart = 8.dp,
        bottomEnd = 8.dp,
    )
    val CashFlowNetFooter: Shape = RoundedCornerShape(
        topStart = 8.dp,
        topEnd = 8.dp,
        bottomStart = 24.dp,
        bottomEnd = 24.dp,
    )
    val BadgeLarge: Shape = RoundedCornerShape(14.dp)
    val BadgeMedium: Shape = RoundedCornerShape(12.dp)

    fun topRounded(radius: Dp): Shape = RoundedCornerShape(
        topStart = radius,
        topEnd = radius,
    )
}
