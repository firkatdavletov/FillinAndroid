package com.firkat.fillin.feature.operationhistory.ui

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.firkat.fillin.R
import com.firkat.fillin.feature.operationhistory.domain.model.Operation
import com.firkat.fillin.feature.operationhistory.domain.model.OperationStatus
import com.firkat.fillin.feature.operationhistory.domain.model.OperationType
import com.firkat.fillin.fmdesignsystem.FMTheme
import com.firkat.fillin.ui.component.CategoryInitialBadge
import java.math.BigDecimal
import java.time.LocalDate

@Composable
internal fun OperationItem(
    operation: Operation,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    wide: Boolean = false
) {
    val isIncome = operation.type == OperationType.Income
    val hasRefund = operation.type == OperationType.Expense && operation.refundedAmount.signum() > 0
    val isFullyRefunded = hasRefund && operation.refundedAmount >= operation.originalAmount
    val amount = formatOperationAmount(operation.amount, operation.currency, operation.type)
    val amountColor = when {
        isFullyRefunded -> MaterialTheme.colorScheme.onSurfaceVariant
        isIncome -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val amountStyle = FMTheme.typography.status.copy(
        color = amountColor,
        fontSize = if (wide) 16.sp else 14.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.045).em,
        textDecoration = if (isFullyRefunded) TextDecoration.LineThrough else TextDecoration.None
    )

    BoxWithConstraints(modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick)) {
        val compact = maxWidth < 310.dp || LocalDensity.current.fontScale >= 1.5f
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp)
                .padding(horizontal = if (wide) 18.dp else 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (wide) 13.dp else 9.dp)
        ) {
            CategoryInitialBadge(
                categoryName = operation.categoryName,
                size = if (wide) 44.dp else 36.dp,
                maxFontSize = if (wide) 19 else 16
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = operation.categoryName,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = FMTheme.typography.subtitle.copy(fontSize = if (wide) 16.sp else 15.sp, lineHeight = 20.sp),
                    fontWeight = FontWeight.SemiBold
                )
                operation.description?.takeIf(String::isNotBlank)?.let { description ->
                    Text(
                        text = description,
                        style = FMTheme.typography.description.copy(fontSize = 13.sp, lineHeight = 18.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (hasRefund) {
                    Text(
                        text = stringResource(
                            if (isFullyRefunded) {
                                R.string.operation_history_fully_refunded
                            } else {
                                R.string.operation_history_partially_refunded
                            }
                        ),
                        style = FMTheme.typography.status.copy(fontSize = 12.sp, lineHeight = 17.sp),
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                if (compact) Text(amount, style = amountStyle)
            }
            if (!compact) {
                Text(amount, modifier = Modifier.widthIn(max = 160.dp), style = amountStyle, textAlign = TextAlign.End)
            }
            if (wide && !compact) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Preview(name = "Fully refunded")
@Preview(name = "Fully refunded, dark", uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Fully refunded, compact", widthDp = 320)
@Preview(name = "Fully refunded, large font", widthDp = 320, fontScale = 2f)
@Composable
private fun OperationItemFullyRefundedPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) {
        Surface { OperationItem(previewOperation.copy(refundedAmount = previewOperation.originalAmount), onClick = {}) }
    }
}

@Preview(name = "Partially refunded")
@Preview(name = "Partially refunded, dark", uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Partially refunded, compact", widthDp = 320)
@Preview(name = "Partially refunded, large font", widthDp = 320, fontScale = 2f)
@Composable
private fun OperationItemPartiallyRefundedPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) {
        Surface { OperationItem(previewOperation.copy(refundedAmount = BigDecimal("300.00")), onClick = {}) }
    }
}

private val previewOperation = Operation(
    id = "preview",
    categoryName = "Продукты",
    description = "Покупки для семейного ужина и завтрака на выходных",
    amount = BigDecimal("1200.00"),
    currency = "KZT",
    originalAmount = BigDecimal("1200.00"),
    originalCurrency = "KZT",
    occurredOn = LocalDate.of(2026, 10, 25),
    status = OperationStatus.Posted,
    version = 0,
    categoryIconCode = "FOOD"
)

@Preview(name = "Expense with long description")
@Preview(name = "Expense with long description, dark", uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Compact", widthDp = 320)
@Preview(name = "Large font", widthDp = 320, fontScale = 2f)
@Preview(name = "Wide", widthDp = 840)
@Composable
private fun OperationItemExpensePreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) { Surface { OperationItem(previewOperation, onClick = {}) } }
}

@Preview(name = "Income with unknown icon and no description")
@Preview(name = "Income with unknown icon and no description, dark", uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun OperationItemIncomePreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) {
        Surface {
            OperationItem(
                previewOperation.copy(
                    type = OperationType.Income,
                    categoryName = "Зарплата",
                    categoryIconCode = "",
                    description = null
                ),
                onClick = {}
            )
        }
    }
}
