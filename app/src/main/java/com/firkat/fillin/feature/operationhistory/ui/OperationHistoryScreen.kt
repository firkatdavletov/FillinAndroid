package com.firkat.fillin.feature.operationhistory.ui

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.result.LocalResultEventBus
import androidx.navigation3.runtime.result.ResultEffect
import com.firkat.fillin.R
import com.firkat.fillin.feature.operationhistory.domain.model.Operation
import com.firkat.fillin.feature.operationhistory.domain.model.OperationPeriodTotals
import com.firkat.fillin.feature.operationhistory.domain.model.OperationStatus
import com.firkat.fillin.feature.operationhistory.domain.model.OperationType
import com.firkat.fillin.feature.operationhistory.ui.bottomsheets.OperationHistoryBottomSheetHost
import com.firkat.fillin.feature.sync.ui.BudgetSyncViewModel
import com.firkat.fillin.fmdesignsystem.FMPrimaryButton
import com.firkat.fillin.fmdesignsystem.FMTheme
import com.firkat.fillin.ui.component.RefreshableContent
import com.firkat.fillin.ui.component.showSaldomiSnackbar
import com.firkat.fillin.ui.format.formatMoney
import com.firkat.fillin.ui.theme.FillinTheme
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun OperationHistoryRoute(
    viewModel: OperationHistoryViewModel = koinViewModel(),
    snackbarHostState: androidx.compose.material3.SnackbarHostState,
    onOperationClick: (String, String) -> Unit,
    onCreateOperationClick: () -> Unit,
    onBack: () -> Unit = {},
    bottomBarOverlap: Dp = 0.dp,
    readOnly: Boolean = false,
    syncViewModel: BudgetSyncViewModel = koinViewModel(),
    parentHandlesTopInset: Boolean = false
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sync by syncViewModel.context.collectAsStateWithLifecycle()
    val resultKey = rememberSaveable { "operation-history-${UUID.randomUUID()}" }
    val resultBus = LocalResultEventBus.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    ResultEffect<EditOperationResult>(resultKey = resultKey) { result ->
        resultBus.removeResult(resultKey)
        scope.launch {
            snackbarHostState.showSaldomiSnackbar(
                resources.getString(result.outcome.historyMessage),
                type = com.firkat.fillin.ui.component.SnackbarType.Success
            )
        }
    }
    DisposableEffect(resultBus, resultKey) {
        onDispose { resultBus.removeResult(resultKey) }
    }
    OperationHistoryScreen(
        state = state,
        onEvent = viewModel::onEvent,
        onOperationClick = { id -> onOperationClick(id, resultKey) },
        onCreateOperationClick = onCreateOperationClick,
        canWrite = sync.canWrite && !readOnly,
        bottomBarOverlap = bottomBarOverlap,
        onBack = onBack,
        parentHandlesTopInset = parentHandlesTopInset
    )
}

internal val EditOperationOutcome.historyMessage: Int
    @StringRes get() = when (this) {
        EditOperationOutcome.Updated -> R.string.edit_operation_saved
        EditOperationOutcome.Corrected -> R.string.edit_operation_corrected
        EditOperationOutcome.Refunded -> R.string.edit_operation_refund_saved
    }

@Composable
fun OperationHistoryScreen(
    state: OperationHistoryUiState,
    onEvent: (OperationHistoryEvent) -> Unit,
    onOperationClick: (String) -> Unit = {},
    onBack: () -> Unit = {},
    bottomBarOverlap: Dp = 0.dp,
    onCreateOperationClick: () -> Unit = {},
    canWrite: Boolean = true,
    parentHandlesTopInset: Boolean = false
) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().testTag("operation_history_screen")
            .background(MaterialTheme.colorScheme.background)
            .then(if (parentHandlesTopInset) Modifier else Modifier.statusBarsPadding()),
        contentAlignment = Alignment.TopCenter
    ) {
        val wide = maxWidth > 700.dp
        val totals: @Composable (Modifier) -> Unit = { modifier ->
            OperationHistoryTotals(
                totals = state.periodTotals,
                selectedType = state.filters.type,
                isLoading = state.isInitialLoading,
                onTypeSelected = { onEvent(OperationHistoryEvent.TypeSelected(it)) },
                modifier = modifier,
                stacked = wide
            )
        }
        val list: @Composable (Modifier) -> Unit = { modifier ->
            key(state.filters.dateFrom, state.filters.dateTo) {
                OperationHistoryContent(
                    state = state,
                    onOperationClick = onOperationClick,
                    onCreateOperationClick = onCreateOperationClick,
                    canWrite = canWrite,
                    onRefresh = { onEvent(OperationHistoryEvent.Refresh) },
                    onRetry = { onEvent(OperationHistoryEvent.Retry) },
                    onLoadNextPage = { onEvent(OperationHistoryEvent.LoadNextPage) },
                    bottomBarOverlap = if (parentHandlesTopInset) 0.dp else bottomBarOverlap,
                    wide = wide,
                    modifier = modifier
                )
            }
        }
        Column(
            modifier = Modifier
                .padding(horizontal = if (wide) 32.dp else 16.dp)
                .widthIn(max = 1080.dp)
                .fillMaxWidth()
                .padding(bottom = if (parentHandlesTopInset) bottomBarOverlap else 0.dp)
                .padding(top = if (wide) 32.dp else 22.dp),
            verticalArrangement = Arrangement.spacedBy(if (wide) 24.dp else 16.dp)
        ) {
            OperationHistoryHeader(
                dateFrom = state.filters.dateFrom,
                dateTo = state.filters.dateTo,
                isCustomPeriod = state.isCustomPeriod,
                onPeriodClick = { onEvent(OperationHistoryEvent.PeriodFilterOpened) },
                onPeriodReset = { onEvent(OperationHistoryEvent.PeriodFilterReset) },
                wide = wide
            )
            if (wide) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                    totals(Modifier.weight(0.65f))
                    list(Modifier.weight(1.45f))
                }
            } else {
                totals(Modifier)
                list(Modifier.weight(1f))
            }
        }
    }
    OperationHistoryBottomSheetHost(
        showPeriodFilter = state.isPeriodFilterVisible,
        dateFrom = state.filters.dateFrom,
        dateTo = state.filters.dateTo,
        onPeriodSelected = { from, to -> onEvent(OperationHistoryEvent.PeriodSelected(from, to)) },
        onDismiss = { onEvent(OperationHistoryEvent.PeriodFilterClosed) }
    )
}

@Suppress("ktlint:standard:property-naming")
private const val HistoryLoadingDelayMillis = 300L

@Composable
private fun OperationHistoryContent(
    state: OperationHistoryUiState,
    onOperationClick: (String) -> Unit,
    onCreateOperationClick: () -> Unit,
    canWrite: Boolean,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onLoadNextPage: () -> Unit,
    bottomBarOverlap: Dp,
    wide: Boolean,
    modifier: Modifier = Modifier
) {
    val latestState by rememberUpdatedState(state)
    var displayedSnapshot by remember { mutableStateOf(state) }
    var contentVisible by remember { mutableStateOf(true) }
    val opacity = remember { Animatable(1f) }
    val switching = displayedSnapshot.requestId != state.requestId
    var showDelayedLoading by remember(state.requestId) { mutableStateOf(false) }

    // Keep the last displayed result available even if Room answers before the next frame.
    if (!switching) SideEffect { displayedSnapshot = state }

    LaunchedEffect(state.requestId) {
        if (switching) {
            if (opacity.value > 0f) opacity.animateTo(0f, tween(HistoryFadeOutMillis))
            contentVisible = false
            displayedSnapshot = snapshotFlow { latestState }.first {
                it.requestId == state.requestId && it.resultRequestId == state.requestId
            }
            contentVisible = true
            opacity.animateTo(1f, tween(HistoryFadeInMillis))
        }
    }

    LaunchedEffect(state.requestId) {
        if (switching && state.resultRequestId != state.requestId) {
            delay(HistoryLoadingDelayMillis.milliseconds)
            showDelayedLoading = true
        }
    }

    Box(modifier.fillMaxWidth()) {
        if (contentVisible) {
            val displayed = if (switching) displayedSnapshot else state
            val hasOperations = displayed.operations.isNotEmpty() && !displayed.isInitialLoading
            key(displayed.requestId) {
                RefreshableContent(
                    isRefreshing = !switching && displayed.isRefreshing,
                    onRefresh = { if (!switching) onRefresh() },
                    hasScrollableContent = hasOperations,
                    modifier = Modifier
                        .graphicsLayer { alpha = opacity.value }
                        .semantics { if (switching) hideFromAccessibility() }
                        .padding(bottom = if (hasOperations) 0.dp else bottomBarOverlap)
                ) {
                    when {
                        displayed.isInitialLoading -> LoadingContent()

                        displayed.error != null && displayed.operations.isEmpty() -> Box(Modifier.fillMaxWidth()) {
                            ErrorContent(error = displayed.error, onRetry = onRetry, enabled = !switching)
                        }

                        displayed.operations.isEmpty() -> Box(Modifier.fillMaxWidth()) {
                            EmptyContent(
                                onCreateOperationClick = onCreateOperationClick,
                                canWrite = canWrite,
                                enabled = !switching
                            )
                        }

                        else -> OperationList(
                            operations = displayed.operations,
                            isLoadingNextPage = displayed.isLoadingNextPage,
                            isRefreshing = displayed.isRefreshing,
                            canLoadMore = displayed.canLoadMore,
                            error = displayed.error,
                            enabled = !switching,
                            onOperationClick = onOperationClick,
                            onLoadNextPage = onLoadNextPage,
                            onRetry = onRetry,
                            bottomBarOverlap = bottomBarOverlap,
                            wide = wide
                        )
                    }
                }
            }
        } else if (showDelayedLoading && state.resultRequestId != state.requestId) {
            LoadingContent(Modifier.padding(bottom = bottomBarOverlap))
        }
    }
}

@Composable
private fun OperationList(
    operations: List<Operation>,
    isLoadingNextPage: Boolean,
    isRefreshing: Boolean,
    canLoadMore: Boolean,
    error: OperationHistoryError?,
    enabled: Boolean,
    onOperationClick: (String) -> Unit,
    onLoadNextPage: () -> Unit,
    onRetry: () -> Unit,
    bottomBarOverlap: Dp,
    wide: Boolean,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val operationDayGroups =
        remember(operations) {
            groupOperationsByDate(operations)
        }
    val dayHeaderStyle = FMTheme.typography.status.copy(
        fontSize = if (wide) 13.sp else 12.sp,
        lineHeight = 18.sp
    )
    val reachedListEnd by remember {
        derivedStateOf {
            val lastVisibleIndex =
                listState.layoutInfo.visibleItemsInfo
                    .lastOrNull()
                    ?.index ?: -1
            val totalItems = listState.layoutInfo.totalItemsCount
            totalItems > 0 && lastVisibleIndex >= totalItems - 1
        }
    }

    LaunchedEffect(
        reachedListEnd,
        isLoadingNextPage,
        isRefreshing,
        canLoadMore,
        error,
        enabled
    ) {
        if (
            reachedListEnd &&
            !isLoadingNextPage &&
            !isRefreshing &&
            canLoadMore &&
            error == null &&
            enabled
        ) {
            onLoadNextPage()
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("operation_history_list"),
        state = listState,
        userScrollEnabled = enabled,
        contentPadding =
            PaddingValues(
                top = 4.dp,
                bottom = 12.dp + bottomBarOverlap
            )
    ) {
        operationDayGroups.forEach { group ->
            item(key = "date-${group.date}", contentType = "day-header") {
                Row(
                    modifier =
                        Modifier
                            .historyGroupCell(MaterialTheme.colorScheme.surfaceContainer, topBorder = true)
                            .semantics { heading() }
                            .padding(horizontal = if (wide) 18.dp else 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatDateHeader(group.date),
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = dayHeaderStyle
                    )
                    Text(
                        text = formatDayTotals(group.totals),
                        modifier = Modifier.widthIn(max = 150.dp),
                        style = dayHeaderStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End
                    )
                }
            }

            itemsIndexed(
                items = group.operations,
                key = { _, operation -> operation.id },
                contentType = { _, _ -> "operation" }
            ) { index, operation ->
                OperationItem(
                    operation = operation,
                    onClick = { onOperationClick(operation.id) },
                    modifier = Modifier
                        .padding(bottom = if (index == group.operations.lastIndex) 14.dp else 0.dp)
                        .historyGroupCell(MaterialTheme.colorScheme.surfaceContainerLow)
                        .testTag("operation-${operation.id}"),
                    enabled = enabled,
                    wide = wide
                )
            }
        }

        if (isLoadingNextPage) {
            item(key = "next-page-loading") {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        }

        if (error != null) {
            item(key = "next-page-error") {
                ErrorContent(
                    error = error,
                    onRetry = onRetry,
                    enabled = enabled,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp)
                )
            }
        }
    }
}

@Composable
private fun Modifier.historyGroupCell(
    background: Color,
    topBorder: Boolean = false
): Modifier {
    val border = MaterialTheme.colorScheme.outlineVariant
    return fillMaxWidth().background(background).drawBehind {
        val line = 1.dp.toPx()
        val inset = line / 2
        drawLine(border, Offset(inset, 0f), Offset(inset, size.height), line)
        drawLine(border, Offset(size.width - inset, 0f), Offset(size.width - inset, size.height), line)
        drawLine(border, Offset(0f, size.height - inset), Offset(size.width, size.height - inset), line)
        if (topBorder) drawLine(border, Offset(0f, inset), Offset(size.width, inset), line)
    }
}

@Composable
private fun LoadingContent(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(Modifier.testTag("history-list-loading"))
    }
}

@Composable
private fun EmptyContent(
    onCreateOperationClick: () -> Unit,
    canWrite: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Column(
        modifier = modifier.historyGroupCell(MaterialTheme.colorScheme.surfaceContainerLow, topBorder = true)
            .heightIn(min = 140.dp).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.operation_history_empty),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (canWrite) {
            FMPrimaryButton(
                text = stringResource(R.string.notice),
                onClick = onCreateOperationClick,
                enabled = enabled,
                modifier = Modifier.testTag("history-create")
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Preview(showBackground = true, widthDp = 360, heightDp = 640, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun EmptyHistoryPreview() {
    FillinTheme(dynamicColor = false) { EmptyContent(onCreateOperationClick = {}, canWrite = true) }
}

@Preview(showBackground = true, widthDp = 320, heightDp = 480, fontScale = 2f)
@Composable
private fun EmptyHistoryLargeFontPreview() {
    FillinTheme(dynamicColor = false) { EmptyContent(onCreateOperationClick = {}, canWrite = true) }
}

@Preview(showBackground = true, widthDp = 840, heightDp = 900)
@Composable
private fun EmptyHistoryWidePreview() {
    FillinTheme(dynamicColor = false) { EmptyContent(onCreateOperationClick = {}, canWrite = true) }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Preview(showBackground = true, widthDp = 360, heightDp = 640, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun ReadOnlyEmptyHistoryPreview() {
    FillinTheme(dynamicColor = false) { EmptyContent(onCreateOperationClick = {}, canWrite = false) }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Preview(showBackground = true, widthDp = 360, heightDp = 640, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun DisabledEmptyHistoryPreview() {
    FillinTheme(dynamicColor = false) {
        EmptyContent(onCreateOperationClick = {}, canWrite = true, enabled = false)
    }
}

@Composable
private fun ErrorContent(
    error: OperationHistoryError,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Column(
        modifier = modifier.historyGroupCell(MaterialTheme.colorScheme.surfaceContainerLow, topBorder = true)
            .heightIn(min = 140.dp).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(error.messageResource),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge
        )
        FMPrimaryButton(
            text = stringResource(R.string.operation_history_retry),
            onClick = onRetry,
            enabled = enabled,
            modifier = Modifier.padding(top = 16.dp)
        )
    }
}

internal val OperationHistoryError.messageResource: Int
    @StringRes get() =
        when (this) {
            OperationHistoryError.MissingApiToken,
            OperationHistoryError.Unauthorized
            -> R.string.operation_history_error_unauthorized

            OperationHistoryError.Forbidden -> R.string.operation_history_error_forbidden

            OperationHistoryError.InvalidRequest -> R.string.operation_history_error_invalid_request

            OperationHistoryError.NotFound -> R.string.operation_history_error_not_found

            OperationHistoryError.Conflict -> R.string.operation_history_error_conflict

            OperationHistoryError.Network -> R.string.operation_history_error_network

            OperationHistoryError.InvalidResponse -> R.string.operation_history_error_invalid_response

            OperationHistoryError.UnlinkBeforeCategoryChange -> R.string.plan_link_unlink_before_category

            OperationHistoryError.Unknown -> R.string.operation_history_error_generic
        }

fun formatOperationAmount(
    amount: BigDecimal,
    currency: String,
    type: OperationType
): String = (
    if (amount.signum() == 0) {
        ""
    } else if (type == OperationType.Income) {
        "+"
    } else {
        "−"
    }
    ) + formatMoney(amount, currency)

internal fun formatDateHeader(
    date: LocalDate
): String = date.format(
    DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("ru"))
)

private fun formatDayTotals(
    totals: List<OperationDayTotal>
): String = totals.groupBy(OperationDayTotal::currency).entries.joinToString("\n") { (currency, amounts) ->
    val amount = amounts.sumOf { if (it.type == OperationType.Expense) -it.amount else it.amount }
    val amountType = if (amount.signum() < 0) OperationType.Expense else OperationType.Income
    formatOperationAmount(amount.abs(), currency, amountType)
}

@Preview(name = "Operations", showBackground = true, widthDp = 400, heightDp = 790)
@Preview(name = "Operations dark", showBackground = true, widthDp = 400, heightDp = 790, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Operations wide", showBackground = true, widthDp = 840, heightDp = 900)
@Preview(name = "Operations wide dark", widthDp = 840, heightDp = 900, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Operations large font", showBackground = true, widthDp = 320, heightDp = 790, fontScale = 2f)
@Composable
private fun OperationHistoryPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) {
        OperationHistoryScreen(
            state =
                OperationHistoryUiState(
                    periodTotals = OperationPeriodTotals(expenses = BigDecimal("15000.00")),
                    operations =
                        listOf(
                            Operation(
                                id = "preview",
                                categoryName = "Продукты",
                                description = "Супермаркет",
                                amount = BigDecimal("15000.00"),
                                currency = "KZT",
                                originalAmount = BigDecimal("30.00"),
                                originalCurrency = "USD",
                                occurredOn = LocalDate.of(2026, 10, 6),
                                status = OperationStatus.Posted,
                                version = 0
                            )
                        ),
                    isInitialLoading = false
                ),
            onEvent = {}
        )
    }
}
