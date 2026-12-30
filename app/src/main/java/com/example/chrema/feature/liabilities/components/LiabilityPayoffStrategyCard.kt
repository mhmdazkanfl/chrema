package com.example.chrema.feature.liabilities.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatAprPercent
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.feature.liabilities.analytics.PayoffStrategyInsight
import com.example.chrema.feature.liabilities.analytics.PayoffStrategyMode
import com.example.chrema.feature.liabilities.analytics.UpcomingDueSummary
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.util.Locale

@Composable
internal fun LiabilityPayoffInsightCard(
    nextDue: UpcomingDueSummary?,
    strategyInsight: PayoffStrategyInsight?,
    selectedStrategy: PayoffStrategyMode,
    isValuesVisible: Boolean,
    locale: Locale,
    onSelectStrategy: (PayoffStrategyMode) -> Unit,
    onLiabilityClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    if ((nextDue == null) && (strategyInsight == null)) return
    val spacing = ChremaThemeDefaults.spacing
    val extended = ChremaThemeDefaults.extendedColors
    val hiddenText = stringResource(R.string.home_balance_hidden)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
        ) {
            if (nextDue != null) {
                val dueDescription = when (nextDue.daysUntilDue) {
                    0L -> stringResource(R.string.liabilities_strategy_due_today, nextDue.name)
                    1L -> stringResource(R.string.liabilities_strategy_due_tomorrow, nextDue.name)
                    else -> pluralStringResource(
                        R.plurals.liabilities_strategy_due_in_days,
                        nextDue.daysUntilDue.toInt(),
                        nextDue.name,
                        nextDue.daysUntilDue.toInt(),
                    )
                }
                val isUrgent = nextDue.daysUntilDue <= 5L
                val formattedMin = remember(nextDue.minimumPayment, locale) {
                    nextDue.minimumPayment?.let { formatCurrency(it, locale) }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable(role = Role.Button) { onLiabilityClick(nextDue.liabilityId) }
                        .padding(vertical = spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isUrgent) {
                            extended.warningContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        contentColor = if (isUrgent) {
                            extended.onWarningContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_calendar_today),
                            contentDescription = null,
                            modifier = Modifier
                                .padding(spacing.sm)
                                .size(20.dp),
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(spacing.xxs),
                    ) {
                        Text(
                            text = stringResource(R.string.liabilities_strategy_next_due_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                        Text(
                            text = dueDescription,
                            style = MaterialTheme.typography.titleSmallEmphasized.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = if (isUrgent) extended.warning else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (formattedMin != null) {
                        Text(
                            text = if (isValuesVisible) formattedMin else hiddenText,
                            style = MaterialTheme.typography.titleSmallEmphasized.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }

            if ((nextDue != null) && (strategyInsight != null)) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )
            }

            if (strategyInsight != null) {
                val avalancheLabel = stringResource(R.string.liabilities_strategy_avalanche)
                val snowballLabel = stringResource(R.string.liabilities_strategy_snowball)
                val leadingShapes = ButtonGroupDefaults.connectedLeadingButtonShapes()
                val trailingShapes = ButtonGroupDefaults.connectedTrailingButtonShapes()
                val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.liabilities_strategy_title),
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                ButtonGroup(
                    overflowIndicator = { menuState ->
                        ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
                    },
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectableGroup(),
                ) {
                    customItem(
                        buttonGroupContent = {
                            val interactionSource = remember { MutableInteractionSource() }
                            FilledTonalToggleButton(
                                checked = selectedStrategy == PayoffStrategyMode.AVALANCHE,
                                onCheckedChange = { onSelectStrategy(PayoffStrategyMode.AVALANCHE) },
                                buttonSize = ToggleButtonSize.Small,
                                shapes = leadingShapes,
                                contentPadding = PaddingValues(horizontal = spacing.sm, vertical = spacing.none),
                                interactionSource = interactionSource,
                                modifier = Modifier
                                    .weight(1f)
                                    .animateWidth(
                                        interactionSource = interactionSource,
                                        compressionLimit = spacing.xs,
                                    )
                                    .semantics { role = Role.RadioButton },
                            ) {
                                Text(
                                    text = avalancheLabel,
                                    style = MaterialTheme.typography.labelMediumEmphasized,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        },
                        menuContent = { state ->
                            DropdownMenuItem(
                                text = { Text(text = avalancheLabel) },
                                onClick = {
                                    onSelectStrategy(PayoffStrategyMode.AVALANCHE)
                                    state.dismiss()
                                },
                            )
                        },
                    )
                    customItem(
                        buttonGroupContent = {
                            val interactionSource = remember { MutableInteractionSource() }
                            FilledTonalToggleButton(
                                checked = selectedStrategy == PayoffStrategyMode.SNOWBALL,
                                onCheckedChange = { onSelectStrategy(PayoffStrategyMode.SNOWBALL) },
                                buttonSize = ToggleButtonSize.Small,
                                shapes = trailingShapes,
                                contentPadding = PaddingValues(horizontal = spacing.sm, vertical = spacing.none),
                                interactionSource = interactionSource,
                                modifier = Modifier
                                    .weight(1f)
                                    .animateWidth(
                                        interactionSource = interactionSource,
                                        compressionLimit = spacing.xs,
                                    )
                                    .semantics { role = Role.RadioButton },
                            ) {
                                Text(
                                    text = snowballLabel,
                                    style = MaterialTheme.typography.labelMediumEmphasized,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        },
                        menuContent = { state ->
                            DropdownMenuItem(
                                text = { Text(text = snowballLabel) },
                                onClick = {
                                    onSelectStrategy(PayoffStrategyMode.SNOWBALL)
                                    state.dismiss()
                                },
                            )
                        },
                    )
                }

                AnimatedContent(
                    targetState = selectedStrategy,
                    transitionSpec = {
                        fadeIn(animationSpec = fadeSpec) togetherWith fadeOut(animationSpec = fadeSpec)
                    },
                    label = "payoffStrategyModeText",
                ) { mode ->
                    val targetId = if (mode == PayoffStrategyMode.AVALANCHE) {
                        strategyInsight.avalancheTargetId
                    } else {
                        strategyInsight.snowballTargetId
                    }
                    val formattedApr = remember(strategyInsight.avalancheTargetApr, locale) {
                        formatAprPercent(strategyInsight.avalancheTargetApr, locale)
                    }
                    val formattedSnowballBalance = remember(strategyInsight.snowballTargetBalance, locale) {
                        formatCurrency(strategyInsight.snowballTargetBalance, locale)
                    }
                    val description = if (mode == PayoffStrategyMode.AVALANCHE) {
                        stringResource(
                            R.string.liabilities_strategy_avalanche_desc,
                            strategyInsight.avalancheTargetName,
                            formattedApr,
                        )
                    } else {
                        stringResource(
                            R.string.liabilities_strategy_snowball_desc,
                            strategyInsight.snowballTargetName,
                            if (isValuesVisible) formattedSnowballBalance else hiddenText,
                        )
                    }
                    val savedText = strategyInsight.avalancheInterestSaved?.let { saved ->
                        val formattedSaved = remember(saved, locale) {
                            formatCurrency(saved, locale)
                        }
                        stringResource(
                            R.string.liabilities_strategy_interest_saved,
                            if (isValuesVisible) formattedSaved else hiddenText,
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(role = Role.Button) { onLiabilityClick(targetId) }
                            .padding(horizontal = spacing.xs, vertical = spacing.xs),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (savedText != null) {
                            Text(
                                text = savedText,
                                style = MaterialTheme.typography.labelMediumEmphasized.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = extended.income,
                            )
                        }
                    }
                }
            }
        }
    }
}
