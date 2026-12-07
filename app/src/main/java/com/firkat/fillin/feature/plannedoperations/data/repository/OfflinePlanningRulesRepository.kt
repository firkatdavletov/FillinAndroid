package com.firkat.fillin.feature.plannedoperations.data.repository

import com.firkat.fillin.feature.plannedoperations.domain.model.PlanningFrequency
import com.firkat.fillin.feature.plannedoperations.domain.model.PlanningRule
import com.firkat.fillin.feature.plannedoperations.domain.repository.PlannedOperationsException
import com.firkat.fillin.feature.plannedoperations.domain.repository.PlanningRulesRepository
import com.firkat.fillin.feature.sync.data.BudgetLocalFailure
import com.firkat.fillin.feature.sync.data.BudgetStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class OfflinePlanningRulesRepository(private val store: BudgetStore) : PlanningRulesRepository {
    override fun observeRule(
        id: String
    ) = store.observePlanningRules(includeSettled = true, includeInactiveIncomeRules = true).map { rules ->
        rules.firstOrNull {
            it.id ==
                id
        }
    }
    override fun requestSync() = store.requestSync()
    override fun observeRules() = store.observePlanningRules().mapErrors()

    override fun observeRecurringRules() = store.observePlanningRules(includeInactiveIncomeRules = true)
        .map { rules -> rules.filter { it.frequency != PlanningFrequency.Once } }
        .mapErrors()

    private fun Flow<List<PlanningRule>>.mapErrors() = catch { e ->
        if (e is BudgetLocalFailure) {
            throw if (e.code ==
                "forbidden"
            ) {
                PlannedOperationsException.Forbidden
            } else {
                PlannedOperationsException.InvalidRequest
            }
        }
        throw e
    }
}
