package com.example.chrema.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import com.example.chrema.ui.components.ChremaEmptyStateAnimatedBadge
import com.example.chrema.ui.theme.ChremaThemeDefaults

private const val HALO_BASE_ALPHA = 0.34f
private const val SECONDARY_SATELLITE_ALPHA = 0.72f

@Immutable
data class ChremaEmptyStateAction(
    val label: String,
    val onClick: () -> Unit,
    @param:DrawableRes val iconRes: Int? = null,
)

@Immutable
data class ChremaEmptyStateColors(
    val containerColor: Color,
    val badgeContainerColor: Color,
    val badgeHaloColor: Color,
    val badgeAccentColor: Color,
    val badgeSecondaryAccentColor: Color,
    val iconTint: Color,
    val titleColor: Color,
    val descriptionColor: Color,
)

enum class ChremaEmptyStateSize {
    Standard,
    Compact,
}

enum class ChremaEmptyStateActionStyle {
    Filled,
    Tonal,
}

object ChremaEmptyStateDefaults {

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    val PrimaryPolygons: List<RoundedPolygon> = listOf(
        MaterialShapes.Cookie9Sided,
        MaterialShapes.SoftBurst,
        MaterialShapes.Clover8Leaf,
        MaterialShapes.Flower,
    )

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    val SecondaryPolygons: List<RoundedPolygon> = listOf(
        MaterialShapes.Cookie6Sided,
        MaterialShapes.Clover4Leaf,
        MaterialShapes.Sunny,
        MaterialShapes.Puffy,
    )

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    val TertiaryPolygons: List<RoundedPolygon> = listOf(
        MaterialShapes.SoftBoom,
        MaterialShapes.Cookie7Sided,
        MaterialShapes.Sunny,
        MaterialShapes.PuffyDiamond,
    )

    @Composable
    fun colors(
        containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
        badgeContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
        badgeHaloColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = HALO_BASE_ALPHA),
        badgeAccentColor: Color = MaterialTheme.colorScheme.tertiaryContainer,
        badgeSecondaryAccentColor: Color = MaterialTheme.colorScheme.secondaryContainer.copy(
            alpha = SECONDARY_SATELLITE_ALPHA,
        ),
        iconTint: Color = MaterialTheme.colorScheme.onPrimaryContainer,
        titleColor: Color = MaterialTheme.colorScheme.onSurface,
        descriptionColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    ): ChremaEmptyStateColors = ChremaEmptyStateColors(
        containerColor = containerColor,
        badgeContainerColor = badgeContainerColor,
        badgeHaloColor = badgeHaloColor,
        badgeAccentColor = badgeAccentColor,
        badgeSecondaryAccentColor = badgeSecondaryAccentColor,
        iconTint = iconTint,
        titleColor = titleColor,
        descriptionColor = descriptionColor,
    )

    @Composable
    fun secondaryColors(
        containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
        badgeContainerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
        badgeHaloColor: Color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = HALO_BASE_ALPHA),
        badgeAccentColor: Color = MaterialTheme.colorScheme.primaryContainer,
        badgeSecondaryAccentColor: Color = MaterialTheme.colorScheme.tertiaryContainer.copy(
            alpha = SECONDARY_SATELLITE_ALPHA,
        ),
        iconTint: Color = MaterialTheme.colorScheme.onSecondaryContainer,
        titleColor: Color = MaterialTheme.colorScheme.onSurface,
        descriptionColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    ): ChremaEmptyStateColors = ChremaEmptyStateColors(
        containerColor = containerColor,
        badgeContainerColor = badgeContainerColor,
        badgeHaloColor = badgeHaloColor,
        badgeAccentColor = badgeAccentColor,
        badgeSecondaryAccentColor = badgeSecondaryAccentColor,
        iconTint = iconTint,
        titleColor = titleColor,
        descriptionColor = descriptionColor,
    )

    @Composable
    fun tertiaryColors(
        containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
        badgeContainerColor: Color = MaterialTheme.colorScheme.tertiaryContainer,
        badgeHaloColor: Color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = HALO_BASE_ALPHA),
        badgeAccentColor: Color = MaterialTheme.colorScheme.secondaryContainer,
        badgeSecondaryAccentColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(
            alpha = SECONDARY_SATELLITE_ALPHA,
        ),
        iconTint: Color = MaterialTheme.colorScheme.onTertiaryContainer,
        titleColor: Color = MaterialTheme.colorScheme.onSurface,
        descriptionColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    ): ChremaEmptyStateColors = ChremaEmptyStateColors(
        containerColor = containerColor,
        badgeContainerColor = badgeContainerColor,
        badgeHaloColor = badgeHaloColor,
        badgeAccentColor = badgeAccentColor,
        badgeSecondaryAccentColor = badgeSecondaryAccentColor,
        iconTint = iconTint,
        titleColor = titleColor,
        descriptionColor = descriptionColor,
    )
}

@Composable
fun ChremaEmptyState(
    @DrawableRes iconRes: Int,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    primaryAction: ChremaEmptyStateAction? = null,
    secondaryAction: ChremaEmptyStateAction? = null,
    size: ChremaEmptyStateSize = ChremaEmptyStateSize.Standard,
    colors: ChremaEmptyStateColors = ChremaEmptyStateDefaults.colors(),
    badgePolygons: List<RoundedPolygon> = ChremaEmptyStateDefaults.PrimaryPolygons,
    primaryActionStyle: ChremaEmptyStateActionStyle = ChremaEmptyStateActionStyle.Filled,
) {
    val spacing = ChremaThemeDefaults.spacing
    val isStandard = size == ChremaEmptyStateSize.Standard
    val containerShape = if (isStandard) {
        MaterialTheme.shapes.extraLargeIncreased
    } else {
        MaterialTheme.shapes.extraLarge
    }
    val horizontalPadding = if (isStandard) {
        spacing.emptyStateHorizontal
    } else {
        spacing.emptyStateCompactHorizontal
    }
    val verticalPadding = if (isStandard) {
        spacing.emptyStateVertical
    } else {
        spacing.emptyStateCompactVertical
    }

    Surface(
        modifier = modifier,
        shape = containerShape,
        color = colors.containerColor,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ChremaEmptyStateAnimatedBadge(
                iconRes = iconRes,
                colors = colors,
                polygons = badgePolygons,
                stageSize = if (isStandard) 136.dp else 98.dp,
                badgeSize = if (isStandard) 92.dp else 68.dp,
                iconSize = if (isStandard) 38.dp else 28.dp,
                floatAmplitude = if (isStandard) 3.dp else 2.dp,
            )

            Spacer(modifier = Modifier.height(if (isStandard) spacing.xl else spacing.md))

            Text(
                text = title,
                style = if (isStandard) {
                    MaterialTheme.typography.headlineSmallEmphasized
                } else {
                    MaterialTheme.typography.titleLargeEmphasized
                },
                color = colors.titleColor,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(if (isStandard) spacing.sm else spacing.compactGap))

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.descriptionColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 300.dp),
            )

            if ((primaryAction != null) || (secondaryAction != null)) {
                Spacer(
                    modifier = Modifier.height(
                        if (isStandard) spacing.xl + spacing.sm else spacing.xl,
                    ),
                )

                ChremaEmptyStateActionGroup(
                    primaryAction = primaryAction,
                    secondaryAction = secondaryAction,
                    isStandard = isStandard,
                    primaryActionStyle = primaryActionStyle,
                )
            }
        }
    }
}

@Composable
private fun ChremaEmptyStateActionGroup(
    primaryAction: ChremaEmptyStateAction?,
    secondaryAction: ChremaEmptyStateAction?,
    isStandard: Boolean,
    primaryActionStyle: ChremaEmptyStateActionStyle,
    modifier: Modifier = Modifier,
) {
    val buttonHeight = if (isStandard) {
        ButtonDefaults.MediumContainerHeight
    } else {
        ButtonDefaults.MinHeight
    }
    val primaryShapes = ButtonDefaults.shapesFor(buttonHeight)
    val iconSize = ButtonDefaults.iconSizeFor(buttonHeight)
    val iconSpacing = ButtonDefaults.iconSpacingFor(buttonHeight)
    val primaryTextStyle = if (isStandard) {
        MaterialTheme.typography.titleMediumEmphasized
    } else {
        MaterialTheme.typography.labelLargeEmphasized
    }

    val spacing = ChremaThemeDefaults.spacing
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(
            spacing.inlineGap,
            Alignment.CenterHorizontally,
        ),
        verticalArrangement = Arrangement.spacedBy(
            spacing.inlineGap,
            Alignment.CenterVertically,
        ),
    ) {
        if (primaryAction != null) {
            val contentPadding = ButtonDefaults.contentPaddingFor(
                buttonHeight = buttonHeight,
                hasStartIcon = primaryAction.iconRes != null,
            )
            when (primaryActionStyle) {
                ChremaEmptyStateActionStyle.Filled -> Button(
                    onClick = primaryAction.onClick,
                    shapes = primaryShapes,
                    contentPadding = contentPadding,
                    modifier = Modifier.heightIn(min = buttonHeight),
                ) {
                    ActionButtonContent(
                        action = primaryAction,
                        iconSize = iconSize,
                        iconSpacing = iconSpacing,
                        textStyle = primaryTextStyle,
                    )
                }

                ChremaEmptyStateActionStyle.Tonal -> FilledTonalButton(
                    onClick = primaryAction.onClick,
                    shapes = primaryShapes,
                    contentPadding = contentPadding,
                    modifier = Modifier.heightIn(min = buttonHeight),
                ) {
                    ActionButtonContent(
                        action = primaryAction,
                        iconSize = iconSize,
                        iconSpacing = iconSpacing,
                        textStyle = primaryTextStyle,
                    )
                }
            }
        }

        if (secondaryAction != null) {
            val secondaryHeight = ButtonDefaults.MinHeight
            TextButton(
                onClick = secondaryAction.onClick,
                shapes = ButtonDefaults.shapesFor(secondaryHeight),
                modifier = Modifier.heightIn(min = secondaryHeight),
            ) {
                ActionButtonContent(
                    action = secondaryAction,
                    iconSize = ButtonDefaults.iconSizeFor(secondaryHeight),
                    iconSpacing = ButtonDefaults.iconSpacingFor(secondaryHeight),
                    textStyle = MaterialTheme.typography.labelLargeEmphasized,
                )
            }
        }
    }
}

@Composable
private fun ActionButtonContent(
    action: ChremaEmptyStateAction,
    iconSize: Dp,
    iconSpacing: Dp,
    textStyle: TextStyle,
) {
    if (action.iconRes != null) {
        Icon(
            painter = painterResource(action.iconRes),
            contentDescription = null,
            modifier = Modifier.size(iconSize),
        )
        Spacer(modifier = Modifier.width(iconSpacing))
    }
    Text(
        text = action.label,
        style = textStyle,
    )
}
