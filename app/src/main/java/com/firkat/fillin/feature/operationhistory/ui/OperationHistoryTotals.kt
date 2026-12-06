package com.firkat.fillin.feature.operationhistory.ui

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.firkat.fillin.R
import com.firkat.fillin.feature.operationhistory.domain.model.OperationPeriodTotals
import com.firkat.fillin.feature.operationhistory.domain.model.OperationType
import com.firkat.fillin.fmdesignsystem.FMIcons
import com.firkat.fillin.fmdesignsystem.FMTheme
import com.firkat.fillin.ui.format.formatMoney
import java.math.BigDecimal

internal const val HistoryFadeOutMillis = 150
internal const val HistoryFadeInMillis = 200
private val TotalsMinHeight = 104.dp

@Composable
internal fun OperationHistoryTotals(
    totals: OperationPeriodTotals?,
    selectedType: OperationType?,
    isLoading: Boolean,
    onTypeSelected: (OperationType?) -> Unit,
    modifier: Modifier = Modifier,
    stacked: Boolean = false
) {
    val currency = totals?.currency ?: "KZT"
    AnimatedContent(
        targetState = selectedType,
        modifier = modifier.fillMaxWidth().heightIn(min = TotalsMinHeight).testTag("history-type-totals"),
        contentAlignment = Alignment.CenterStart,
        transitionSpec = {
            (
                fadeIn(tween(HistoryFadeInMillis, delayMillis = HistoryFadeOutMillis)) togetherWith
                    fadeOut(tween(HistoryFadeOutMillis))
                ).using(
                SizeTransform { _, _ -> tween(HistoryFadeOutMillis + HistoryFadeInMillis) }
            )
        },
        label = "History type totals"
    ) { type ->
        if (type != null) {
            SelectedOperationTotal(
                type = type,
                amount = if (type == OperationType.Expense) totals?.expenses else totals?.incomes,
                currency = currency,
                isLoading = isLoading,
                enabled = selectedType == type,
                onReset = { onTypeSelected(null) }
            )
        } else {
            val card: @Composable (OperationType, Modifier) -> Unit = { cardType, cardModifier ->
                OperationTotalCard(
                    type = cardType,
                    amount = if (cardType == OperationType.Expense) totals?.expenses else totals?.incomes,
                    currency = currency,
                    isLoading = isLoading,
                    enabled = selectedType == null,
                    onClick = { onTypeSelected(cardType) },
                    modifier = cardModifier,
                    stacked = stacked
                )
            }
            if (stacked) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OperationType.entries.forEach { card(it, Modifier.fillMaxWidth()) }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OperationType.entries.forEach { card(it, Modifier.weight(1f).fillMaxHeight()) }
                }
            }
        }
    }
}

@Composable
private fun OperationTotalCard(
    type: OperationType,
    amount: BigDecimal?,
    currency: String,
    isLoading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    stacked: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val expense = type == OperationType.Expense
    val foreground = if (expense) colors.onPrimary else colors.onSurface
    Surface(
        modifier = modifier
            .testTag("history-type-${type.apiValue}")
            .clip(RectangleShape)
            .selectable(selected = false, enabled = enabled, role = Role.Button, onClick = onClick),
        shape = RectangleShape,
        color = if (expense) colors.primary else colors.surfaceContainer,
        contentColor = foreground,
        border = if (expense) null else BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(min = TotalsMinHeight)
                .drawBehind {
                    val stripeLength = 104.dp.toPx()
                    clipRect {
                        rotate(36f, pivot = Offset(size.width, 0f)) {
                            for (stripe in 0..17) {
                                drawRect(
                                    color = foreground.copy(alpha = 0.18f),
                                    topLeft = Offset(size.width - 72.dp.toPx() + (6 * stripe).dp.toPx(), -28.dp.toPx()),
                                    size = Size(1.dp.toPx(), stripeLength)
                                )
                            }
                        }
                    }
                }
                .padding(if (stacked) 20.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (stacked) 22.dp else 12.dp, Alignment.Top)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = if (expense) FMIcons.Expense else FMIcons.Income,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(
                        if (expense) R.string.operation_totals_expenses else R.string.operation_totals_incomes
                    ),
                    style = FMTheme.typography.button.copy(fontSize = 14.sp)
                )
            }
            TotalAmount(
                type, amount, currency, isLoading,
                totalAmountStyle(wide = stacked).copy(color = if (expense) foreground else colors.tertiary)
            )
        }
    }
}

@Composable
private fun SelectedOperationTotal(
    type: OperationType,
    amount: BigDecimal?,
    currency: String,
    isLoading: Boolean,
    enabled: Boolean,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth().testTag("history-selected-total"),
        color = colors.surfaceContainer,
        shape = RectangleShape,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Box(Modifier.drawBehind {
            drawRect(colors.secondary, size = Size(3.dp.toPx(), size.height))
        }) {
            Row(
                modifier = Modifier.heightIn(min = TotalsMinHeight).padding(start = 14.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TotalAmount(type, amount, currency, isLoading, totalAmountStyle(wide = false))
                    Text(
                        text = stringResource(
                            if (type == OperationType.Expense) R.string.categories_kind_expense
                            else R.string.categories_kind_income
                        ),
                        style = FMTheme.typography.description,
                        color = colors.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onReset,
                    enabled = enabled,
                    modifier = Modifier.testTag("history-type-reset")
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.operation_totals_reset_type)
                    )
                }
            }
        }
    }
}

private fun totalAmountStyle(wide: Boolean) = FMTheme.typography.displayTitle.copy(
    fontSize = if (wide) 32.sp else 24.sp,
    lineHeight = 1.16.em,
    letterSpacing = (-0.055).em
)

@Composable
private fun TotalAmount(
    type: OperationType,
    amount: BigDecimal?,
    currency: String,
    isLoading: Boolean,
    style: TextStyle,
    modifier: Modifier = Modifier
) {
    val color = if (style.color == Color.Unspecified) LocalContentColor.current else style.color
    if (isLoading && amount == null) {
        CircularProgressIndicator(
            modifier = modifier.size(24.dp).testTag("history-totals-loading-${type.apiValue}"),
            color = color,
            strokeWidth = 2.dp
        )
    } else {
        val largeText = LocalDensity.current.fontScale >= 1.5f
        BasicText(
            text = amount?.let { formatMoney(it, currency) } ?: "—",
            modifier = modifier.testTag("history-total-${type.apiValue}"),
            style = style.copy(color = color, fontWeight = FontWeight.SemiBold),
            maxLines = if (largeText) 2 else 1,
            autoSize = TextAutoSize.StepBased(
                minFontSize = if (largeText) 14.sp else 9.sp,
                maxFontSize = style.fontSize
            )
        )
    }
}

private val PreviewTotals = OperationPeriodTotals(BigDecimal("15000.12"), BigDecimal("1500000.34"))

@Preview(name = "Both types")
@Preview(name = "Both types, dark", uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Both types, large font", widthDp = 320, fontScale = 2f)
@Preview(name = "Both types, wide", widthDp = 840)
@Composable
private fun OperationHistoryTotalsPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) { Surface { OperationHistoryTotals(PreviewTotals, null, false, {}) } }
}

@Preview(name = "Selected expense")
@Preview(name = "Selected expense, dark", uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun SelectedExpenseTotalPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) {
        Surface { OperationHistoryTotals(PreviewTotals, OperationType.Expense, false, {}) }
    }
}

@Preview(name = "Selected income")
@Preview(name = "Selected income, dark", uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun SelectedIncomeTotalPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) {
        Surface { OperationHistoryTotals(PreviewTotals, OperationType.Income, false, {}) }
    }
}

@Preview(name = "Loading totals")
@Preview(name = "Loading totals, dark", uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun LoadingOperationHistoryTotalsPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) { Surface { OperationHistoryTotals(null, null, true, {}) } }
}

@Preview(name = "Loading selected total")
@Preview(name = "Loading selected total, dark", uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun LoadingSelectedOperationHistoryTotalPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) {
        Surface { OperationHistoryTotals(null, OperationType.Expense, true, {}) }
    }
}

@Preview(name = "Unavailable totals")
@Preview(name = "Unavailable totals, dark", uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun UnavailableOperationHistoryTotalsPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) { Surface { OperationHistoryTotals(null, null, false, {}) } }
}
