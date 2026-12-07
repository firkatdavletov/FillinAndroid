package com.firkat.fillin.feature.plannedoperations.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.firkat.fillin.feature.plannedoperations.domain.model.PlannedOperation
import com.firkat.fillin.feature.plannedoperations.domain.model.PlannedOperationPeriod
import com.firkat.fillin.feature.plannedoperations.domain.model.PlannedOperationType
import com.firkat.fillin.feature.plannedoperations.domain.model.PlannedOperationsFilter
import com.firkat.fillin.feature.plannedoperations.domain.model.PlanningRule
import com.firkat.fillin.feature.plannedoperations.domain.repository.PlannedOperationsException
import com.firkat.fillin.feature.plannedoperations.domain.usecase.GetPlannedOperations
import com.firkat.fillin.feature.plannedoperations.domain.usecase.ObservePlanningRules
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

internal enum class PlansSection { Upcoming, Recurring }

internal sealed interface PlansContent<out T> {
    data object Loading : PlansContent<Nothing>
    data class Ready<T>(val items: List<T>) : PlansContent<T>
    data class Error(val error: PlannedOperationsException) : PlansContent<Nothing>
}

internal data class PlansPeriod(val today: LocalDate) {
    val endInclusive: LocalDate get() = today.plusMonths(2).minusDays(1)

    fun filter() = PlannedOperationsFilter(
        period = PlannedOperationPeriod.Custom,
        // The upcoming period also includes all outstanding plans from before today.
        dateFrom = LocalDate.of(1, 1, 1),
        dateTo = endInclusive
    )
}

internal data class MainPlansUiState(
    val period: PlansPeriod,
    val section: PlansSection = PlansSection.Upcoming,
    val type: PlannedOperationType? = null,
    val upcoming: PlansContent<PlannedOperation> = PlansContent.Loading,
    val recurring: PlansContent<PlanningRule> = PlansContent.Loading
)

internal sealed interface MainPlansEvent {
    data class SectionSelected(val section: PlansSection) : MainPlansEvent
    data class TypeSelected(val type: PlannedOperationType?) : MainPlansEvent
    data object Retry : MainPlansEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
internal class MainPlansViewModel(
    private val getPlans: GetPlannedOperations,
    private val observeRules: ObservePlanningRules,
    private val savedStateHandle: SavedStateHandle,
    private val clock: Clock = Clock.system(ZoneId.of("Asia/Almaty"))
) : ViewModel() {
    private val section = savedStateHandle.getStateFlow(SECTION, PlansSection.Upcoming)
    private val type = savedStateHandle.getStateFlow<PlannedOperationType?>(TYPE, null)
    private val upcomingRetry = MutableStateFlow(0)
    private val recurringRetry = MutableStateFlow(0)

    private val upcoming = combine(budgetPeriods(), upcomingRetry) { period, _ -> period }
        .flatMapLatest { period ->
            getPlans.observe(period.filter()).map { it.items }.asPlansContent().map { period to it }
        }

    private val recurring = recurringRetry.flatMapLatest { observeRules.recurring().asPlansContent() }

    val uiState = combine(section, type, upcoming, recurring) { selectedSection, selectedType, plans, rules ->
        MainPlansUiState(plans.first, selectedSection, selectedType, plans.second, rules)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
        initialValue = MainPlansUiState(PlansPeriod(LocalDate.now(clock)), section.value, type.value)
    )

    fun onEvent(
        event: MainPlansEvent
    ) {
        when (event) {
            is MainPlansEvent.SectionSelected -> savedStateHandle[SECTION] = event.section
            is MainPlansEvent.TypeSelected -> savedStateHandle[TYPE] = event.type
            MainPlansEvent.Retry -> when (section.value) {
                PlansSection.Upcoming -> {
                    getPlans.requestSync()
                    upcomingRetry.update { it + 1 }
                }
                PlansSection.Recurring -> {
                    observeRules.requestSync()
                    recurringRetry.update { it + 1 }
                }
            }
        }
    }

    private fun budgetPeriods() = flow {
        while (true) {
            val now = ZonedDateTime.now(clock)
            val today = now.toLocalDate()
            emit(PlansPeriod(today))
            val midnight = today.plusDays(1).atStartOfDay(clock.zone)
            delay(Duration.between(now, midnight).toMillis().coerceAtLeast(1))
        }
    }

    private companion object {
        const val SECTION = "plans-section"
        const val TYPE = "plans-type"
    }
}

private fun <T> Flow<List<T>>.asPlansContent(): Flow<PlansContent<T>> =
    map<List<T>, PlansContent<T>> { PlansContent.Ready(it) }
        .onStart { emit(PlansContent.Loading) }
        .catch { error ->
            if (error is CancellationException || error !is Exception) throw error
            emit(PlansContent.Error(error as? PlannedOperationsException ?: PlannedOperationsException.Unknown))
        }
