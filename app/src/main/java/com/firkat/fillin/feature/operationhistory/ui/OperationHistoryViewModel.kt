package com.firkat.fillin.feature.operationhistory.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.firkat.fillin.feature.operationhistory.domain.model.OperationHistoryFilter
import com.firkat.fillin.feature.operationhistory.domain.repository.OperationHistoryStore
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class OperationHistoryViewModel(
    private val history: OperationHistoryStore,
    private val clock: Clock = Clock.system(ZoneId.of("Asia/Almaty"))
) : ViewModel() {
    private data class Query(
        val filter: OperationHistoryFilter,
        val limit: Int = 20,
        val id: Long = 0,
        val attempt: Int = 0
    )

    private val initialFilter = OperationHistoryFilter.currentMonth(LocalDate.now(clock))
    private val query = MutableStateFlow(Query(initialFilter))
    private val _uiState = MutableStateFlow(
        OperationHistoryUiState(
            filters = initialFilter,
            isInitialLoading = true
        )
    )
    val uiState: StateFlow<OperationHistoryUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            history.context.collect { context ->
                _uiState.update {
                    it.copy(
                        offline = context,
                        isRefreshing = context.isSyncing
                    )
                }
            }
        }
        viewModelScope.launch {
            query.collectLatest { requested ->
                try {
                    history.observeHistory(requested.filter, requested.limit).collect { page ->
                        updateForQuery(requested) {
                            it.copy(
                                operations = page.items,
                                periodTotals = page.totals.takeIf { page.isComplete },
                                canLoadMore = page.nextCursor != null,
                                isInitialLoading = false,
                                isLoadingNextPage = false,
                                error = null,
                                resultRequestId = requested.id,
                                emptyReason = page.emptyReason
                            )
                        }
                    }
                } catch (exception: CancellationException) {
                    throw exception
                } catch (exception: Exception) {
                    updateForQuery(requested) {
                        it.copy(
                            isInitialLoading = false,
                            isLoadingNextPage = false,
                            error = OperationHistoryError.Unknown,
                            resultRequestId = requested.id
                        )
                    }
                }
            }
        }
    }

    private fun updateForQuery(
        requested: Query,
        update: (OperationHistoryUiState) -> OperationHistoryUiState
    ) {
        _uiState.update { state ->
            if (state.requestId == requested.id && query.value == requested) update(state) else state
        }
    }

    fun onEvent(
        event: OperationHistoryEvent
    ) {
        when (event) {
            OperationHistoryEvent.Resume -> {
                val state = _uiState.value
                if (!state.isCustomPeriod) selectFilter(currentMonthFilter(state.filters))
            }

            is OperationHistoryEvent.TypeSelected -> {
                selectFilter(_uiState.value.filters.copy(type = event.type))
            }

            OperationHistoryEvent.PeriodFilterOpened -> {
                _uiState.update { it.copy(isPeriodFilterVisible = true) }
            }

            OperationHistoryEvent.PeriodFilterClosed -> {
                _uiState.update { it.copy(isPeriodFilterVisible = false) }
            }

            OperationHistoryEvent.PeriodFilterReset -> {
                selectPeriod(currentMonthFilter(_uiState.value.filters), isCustomPeriod = false)
            }

            is OperationHistoryEvent.PeriodSelected -> {
                if (event.dateFrom > event.dateTo) return
                val filter = _uiState.value.filters.copy(dateFrom = event.dateFrom, dateTo = event.dateTo)
                selectPeriod(filter, isCustomPeriod = filter != currentMonthFilter(filter))
            }

            OperationHistoryEvent.LoadNextPage -> {
                val state = _uiState.value
                if (state.canLoadMore && !state.isInitialLoading && !state.isLoadingNextPage && state.error == null) {
                    _uiState.update { it.copy(isLoadingNextPage = true) }
                    query.update { it.copy(limit = it.limit + 20) }
                }
            }

            OperationHistoryEvent.Refresh -> {
                history.requestSync()
            }

            OperationHistoryEvent.Retry -> {
                val state = _uiState.value
                if (state.error != null) {
                    val hasOperations = state.operations.isNotEmpty()
                    _uiState.update {
                        it.copy(error = null, isInitialLoading = !hasOperations, isLoadingNextPage = hasOperations)
                    }
                    query.update { it.copy(attempt = it.attempt + 1) }
                }
                history.requestSync()
            }
        }
    }

    private fun currentMonthFilter(
        filter: OperationHistoryFilter
    ): OperationHistoryFilter {
        val period = OperationHistoryFilter.currentMonth(LocalDate.now(clock))
        return filter.copy(dateFrom = period.dateFrom, dateTo = period.dateTo)
    }

    private fun selectPeriod(
        filter: OperationHistoryFilter,
        isCustomPeriod: Boolean
    ) {
        _uiState.update { it.copy(isPeriodFilterVisible = false, isCustomPeriod = isCustomPeriod) }
        selectFilter(filter)
    }

    private fun selectFilter(
        filter: OperationHistoryFilter
    ) {
        val state = _uiState.value
        if (state.filters == filter) return
        val changedPeriod = state.filters.dateFrom != filter.dateFrom || state.filters.dateTo != filter.dateTo
        val request = Query(filter, id = state.requestId + 1)
        _uiState.update {
            it.copy(
                filters = filter,
                operations = emptyList(),
                isInitialLoading = true,
                isLoadingNextPage = false,
                canLoadMore = false,
                periodTotals = if (changedPeriod) null else it.periodTotals,
                error = null,
                requestId = request.id,
                resultRequestId = null,
                emptyReason = null
            )
        }
        query.value = request
    }
}
