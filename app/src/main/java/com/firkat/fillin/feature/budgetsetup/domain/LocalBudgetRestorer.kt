package com.firkat.fillin.feature.budgetsetup.domain

fun interface LocalBudgetRestorer {
    /** Selects an already configured device budget, if one exists. */
    suspend fun restoreCreatedBudget(): Boolean
}
