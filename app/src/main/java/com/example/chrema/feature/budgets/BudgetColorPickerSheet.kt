package com.example.chrema.feature.budgets

import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.text.input.then
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.data.local.entity.BudgetAccentTone
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.util.Locale

private val QuickColorSwatches: List<Int> = listOf(
    0xFF00897B.toInt(),
    0xFF0288D1.toInt(),
    0xFF3949AB.toInt(),
    0xFF8E24AA.toInt(),
    0xFFD81B60.toInt(),
    0xFFE65100.toInt(),
    0xFF689F38.toInt(),
    0xFF546E7A.toInt(),
)

private val HueSpectrumColors: List<Color> = listOf(
    Color(0xFFFF0000),
    Color(0xFFFFFF00),
    Color(0xFF00FF00),
    Color(0xFF00FFFF),
    Color(0xFF0000FF),
    Color(0xFFFF00FF),
    Color(0xFFFF0000),
)

private val ColorWheelColors: List<Color> = listOf(
    Color(0xFFE53935),
    Color(0xFFFB8C00),
    Color(0xFFFDD835),
    Color(0xFF43A047),
    Color(0xFF1E88E5),
    Color(0xFF8E24AA),
    Color(0xFFE53935),
)

private val PreviewCardShape = RoundedCornerShape(20.dp)
private val SvCanvasShape = RoundedCornerShape(20.dp)

@Composable
internal fun ColorWheelDot(
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(14.dp)) {
        drawCircle(
            brush = Brush.sweepGradient(colors = ColorWheelColors),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BudgetColorPickerSheet(
    initialColorArgb: Int,
    budgetName: String,
    onApplyColor: (Int) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        dragHandle = null,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        BudgetColorPickerSheetContent(
            initialColorArgb = initialColorArgb,
            budgetName = budgetName,
            onApplyColor = onApplyColor,
            onDismissRequest = onDismissRequest,
        )
    }
}

@Composable
internal fun BudgetColorPickerSheetContent(
    initialColorArgb: Int,
    budgetName: String,
    onApplyColor: (Int) -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val hapticFeedback = LocalHapticFeedback.current
    val initialHsv = remember(initialColorArgb) {
        FloatArray(3).also { hsv ->
            AndroidColor.colorToHSV(initialColorArgb or 0xFF000000.toInt(), hsv)
        }
    }

    var hue by remember(initialColorArgb) { mutableFloatStateOf(value = initialHsv[0]) }
    var saturation by remember(initialColorArgb) { mutableFloatStateOf(value = initialHsv[1]) }
    var brightness by remember(initialColorArgb) { mutableFloatStateOf(value = initialHsv[2]) }

    val pickedColorArgb = remember(hue, saturation, brightness) {
        AndroidColor.HSVToColor(floatArrayOf(hue, saturation, brightness)) or 0xFF000000.toInt()
    }
    val pickedColor = Color(pickedColorArgb)
    val hexText = remember(pickedColorArgb) { formatHexColor(pickedColorArgb) }
    val hexState = rememberTextFieldState(initialText = hexText.removePrefix("#"))

    val updateFromHsv: (Float, Float, Float) -> Unit = { newHue, newSat, newBrightness ->
        val clampedHue = newHue.coerceIn(0f, 359.9f)
        val clampedSat = newSat.coerceIn(0f, 1f)
        val clampedBrightness = newBrightness.coerceIn(0f, 1f)
        hue = clampedHue
        saturation = clampedSat
        brightness = clampedBrightness
        val nextArgb = AndroidColor.HSVToColor(
            floatArrayOf(clampedHue, clampedSat, clampedBrightness),
        ) or 0xFF000000.toInt()
        val nextHex = "%06X".format(Locale.US, nextArgb and 0x00FFFFFF)
        if (hexState.text.toString() != nextHex) {
            hexState.setTextAndPlaceCursorAtEnd(nextHex)
        }
    }

    LaunchedEffect(hexState) {
        snapshotFlow { hexState.text.toString() }.collect { rawHex ->
            if (rawHex.length == 6) {
                val parsedRgb = rawHex.toIntOrNull(radix = 16)
                if (parsedRgb != null) {
                    val parsedArgb = parsedRgb or 0xFF000000.toInt()
                    val currentArgb = AndroidColor.HSVToColor(
                        floatArrayOf(hue, saturation, brightness),
                    ) or 0xFF000000.toInt()
                    if (parsedArgb != currentArgb) {
                        val hsv = FloatArray(3)
                        AndroidColor.colorToHSV(parsedArgb, hsv)
                        hue = hsv[0]
                        saturation = hsv[1]
                        brightness = hsv[2]
                    }
                }
            }
        }
    }

    val (_, previewContainer, previewOnContainer) = budgetTonePalette(
        tone = BudgetAccentTone.CUSTOM,
        customColorArgb = pickedColorArgb,
    )
    val previewTitle = budgetName.trim().ifBlank {
        stringResource(R.string.budget_color_picker_preview_fallback)
    }
    val monogram = remember(previewTitle) {
        previewTitle.firstOrNull()?.uppercaseChar()?.toString() ?: "B"
    }

    val hexInputTransformation = remember {
        InputTransformation.maxLength(6).then {
            val filtered = asCharSequence()
                .filter { ch ->
                    ((ch in '0'..'9') || (ch in 'a'..'f')) || (ch in 'A'..'F')
                }
                .toString()
                .uppercase(Locale.US)
            if (filtered != asCharSequence().toString()) {
                replace(0, length, filtered)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(
                start = spacing.sheetHorizontal,
                end = spacing.sheetHorizontal,
                top = spacing.xl,
                bottom = spacing.sheetBottom,
            ),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.budget_color_picker_title),
                style = MaterialTheme.typography.titleLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )

            FilledTonalIconButton(
                onClick = onDismissRequest,
                shapes = IconButtonDefaults.shapes(),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = stringResource(R.string.budget_color_picker_close),
                )
            }
        }

        // Live Budget Badge Preview
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = PreviewCardShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(spacing.cardContentPadding),
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = previewContainer,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = monogram,
                            style = MaterialTheme.typography.titleMediumEmphasized,
                            color = previewOnContainer,
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(spacing.xxs),
                ) {
                    Text(
                        text = previewTitle,
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.budget_color_picker_preview_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = spacing.sm,
                            vertical = spacing.xs,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(spacing.compactGap),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            modifier = Modifier.size(14.dp),
                            shape = CircleShape,
                            color = pickedColor,
                            content = {},
                        )
                        Text(
                            text = hexText,
                            style = MaterialTheme.typography.labelMediumEmphasized.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        // 2D Saturation / Brightness Canvas
        SaturationBrightnessCanvas(
            hue = hue,
            saturation = saturation,
            brightness = brightness,
            pickedColor = pickedColor,
            onSaturationBrightnessChange = { newSat, newBrightness ->
                updateFromHsv(hue, newSat, newBrightness)
            },
        )

        // Rainbow Hue Slider
        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            Text(
                text = stringResource(R.string.budget_color_picker_hue_label),
                style = MaterialTheme.typography.labelLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            HueSpectrumBar(
                hue = hue,
                onHueChange = { newHue ->
                    updateFromHsv(newHue, saturation, brightness)
                },
            )
        }

        // Quick-Start Swatches
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            Text(
                text = stringResource(R.string.budget_color_picker_swatches_label),
                style = MaterialTheme.typography.labelLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QuickColorSwatches.forEach { swatchArgb ->
                    val swatchColor = Color(swatchArgb)
                    val isSelected = swatchArgb == pickedColorArgb
                    val cornerRadius by animateDpAsState(
                        targetValue = if (isSelected) 11.dp else 18.dp,
                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                        label = "swatchCornerRadius",
                    )
                    val swatchShape = RoundedCornerShape(cornerRadius)
                    val swatchHex = remember(swatchArgb) { formatHexColor(swatchArgb) }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(swatchShape)
                            .clickable {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val hsv = FloatArray(3)
                                AndroidColor.colorToHSV(swatchArgb, hsv)
                                updateFromHsv(hsv[0], hsv[1], hsv[2])
                            }
                            .semantics {
                                role = Role.RadioButton
                                selected = isSelected
                                contentDescription = swatchHex
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            shape = swatchShape,
                            color = swatchColor,
                        ) {
                            if (isSelected) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_check),
                                        contentDescription = null,
                                        tint = if (swatchColor.luminance() > 0.5f) {
                                            Color.Black
                                        } else {
                                            Color.White
                                        },
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Editable Hex Input (Expressive Tonal Rounded)
        OutlinedTextField(
            state = hexState,
            modifier = Modifier.fillMaxWidth(),
            labelPosition = TextFieldLabelPosition.Inside(),
            label = { Text(text = stringResource(R.string.budget_color_picker_hex_label)) },
            prefix = {
                Text(
                    text = "#",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFeatureSettings = "tnum",
                    ),
                )
            },
            inputTransformation = hexInputTransformation,
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                imeAction = ImeAction.Done,
            ),
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                fontFeatureSettings = "tnum",
            ),
            shape = OutlinedTextFieldDefaults.roundedShape,
            colors = OutlinedTextFieldDefaults.tonalColors(),
        )

        // Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            FilledTonalButton(
                onClick = onDismissRequest,
                shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = ButtonDefaults.MediumContainerHeight),
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    style = MaterialTheme.typography.titleSmallEmphasized,
                )
            }

            Button(
                onClick = { onApplyColor(pickedColorArgb) },
                shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
                modifier = Modifier
                    .weight(1.4f)
                    .heightIn(min = ButtonDefaults.MediumContainerHeight),
            ) {
                Text(
                    text = stringResource(R.string.budget_color_picker_apply),
                    style = MaterialTheme.typography.titleSmallEmphasized,
                )
            }
        }
    }
}

@Composable
private fun SaturationBrightnessCanvas(
    hue: Float,
    saturation: Float,
    brightness: Float,
    pickedColor: Color,
    onSaturationBrightnessChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pureHueColor = remember(hue) {
        Color(AndroidColor.HSVToColor(floatArrayOf(hue, 1f, 1f)))
    }
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

    fun updateFromOffset(offset: Offset, size: IntSize) {
        if ((size.width <= 0) || (size.height <= 0)) return
        val newSat = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
        val newBrightness = (1f - (offset.y / size.height.toFloat())).coerceIn(0f, 1f)
        onSaturationBrightnessChange(newSat, newBrightness)
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(184.dp)
            .clip(SvCanvasShape)
            .border(width = 1.dp, color = borderColor, shape = SvCanvasShape)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    updateFromOffset(offset = offset, size = size)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    updateFromOffset(offset = change.position, size = size)
                }
            },
    ) {
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.White, pureHueColor),
            ),
        )
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color.Black),
            ),
        )

        val thumbCenter = Offset(
            x = (saturation * size.width).coerceIn(0f, size.width),
            y = ((1f - brightness) * size.height).coerceIn(0f, size.height),
        )
        val outerRadius = 12.dp.toPx()
        val innerRadius = 9.5.dp.toPx()

        drawCircle(
            color = Color.Black.copy(alpha = 0.28f),
            radius = outerRadius + 1.5.dp.toPx(),
            center = thumbCenter,
        )
        drawCircle(
            color = pickedColor,
            radius = innerRadius,
            center = thumbCenter,
        )
        drawCircle(
            color = Color.White,
            radius = outerRadius,
            center = thumbCenter,
            style = Stroke(width = 3.dp.toPx()),
        )
    }
}

@Composable
private fun HueSpectrumBar(
    hue: Float,
    onHueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val thumbHueColor = remember(hue) {
        Color(AndroidColor.HSVToColor(floatArrayOf(hue, 1f, 1f)))
    }

    fun updateHueFromX(x: Float, width: Int) {
        if (width <= 0) return
        val fraction = (x / width.toFloat()).coerceIn(0f, 1f)
        onHueChange((fraction * 360f).coerceIn(0f, 359.9f))
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .clip(CircleShape)
            .border(width = 1.dp, color = borderColor, shape = CircleShape)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    updateHueFromX(x = offset.x, width = size.width)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    updateHueFromX(x = change.position.x, width = size.width)
                }
            },
    ) {
        drawRect(
            brush = Brush.horizontalGradient(colors = HueSpectrumColors),
        )

        val radius = (size.height / 2f) - 2.dp.toPx()
        val centerX = ((hue / 360f) * size.width).coerceIn(radius + 2.dp.toPx(), size.width - radius - 2.dp.toPx())
        val center = Offset(x = centerX, y = size.height / 2f)

        drawCircle(
            color = Color.Black.copy(alpha = 0.25f),
            radius = radius + 1.5.dp.toPx(),
            center = center,
        )
        drawCircle(
            color = thumbHueColor,
            radius = radius - 1.dp.toPx(),
            center = center,
        )
        drawCircle(
            color = Color.White,
            radius = radius,
            center = center,
            style = Stroke(width = 2.5.dp.toPx()),
        )
    }
}

@Preview(name = "Color Picker Sheet - Light", showBackground = true)
@Preview(
    name = "Color Picker Sheet - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun BudgetColorPickerSheetContentPreview() {
    ChremaTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            BudgetColorPickerSheetContent(
                initialColorArgb = 0xFF8E24AA.toInt(),
                budgetName = "Travel Fund",
                onApplyColor = {},
                onDismissRequest = {},
            )
        }
    }
}
