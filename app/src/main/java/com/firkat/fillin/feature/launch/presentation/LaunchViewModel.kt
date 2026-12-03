package com.firkat.fillin.feature.launch.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.firkat.fillin.feature.appaccess.domain.AppAccess
import com.firkat.fillin.feature.appaccess.domain.AppMode
import com.firkat.fillin.feature.auth.domain.AuthRepository
import com.firkat.fillin.feature.auth.domain.AuthSession
import com.firkat.fillin.feature.budgetsetup.domain.ActiveBudgetCheck
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

internal enum class LaunchDestination { Main, Auth, BudgetSetup }

internal data class LaunchEffect(
    val destination: LaunchDestination,
    val budgetStatus: ActiveBudgetCheck.Status
)

class LaunchViewModel(
    private val auth: AuthRepository,
    private val budgetCheck: ActiveBudgetCheck,
    private val access: AppAccess
) : ViewModel() {
    // Launch may stop or leave composition while a check is running.
    private val launchEffects = MutableSharedFlow<LaunchEffect>(replay = 1)
    internal val effects = launchEffects.asSharedFlow()
    private var observer: Job? = null

    internal fun start() {
        if (observer != null) return
        observer = viewModelScope.launch { observeBudget() }
    }

    internal fun isCurrent(effect: LaunchEffect): Boolean =
        effects.replayCache.lastOrNull() === effect &&
            effect.budgetStatus == budgetCheck.status.value &&
            effect.budgetStatus.attempt.session == auth.session.value

    private suspend fun observeBudget() {
        var canOfferInitialAuth = true
        combine(budgetCheck.status, access.mode, ::Pair).collect { (status, mode) ->
            val session = status?.attempt?.session ?: return@collect
            if (session != auth.session.value) return@collect

            if (status.attempt.hasSignedOut) canOfferInitialAuth = false
            val destination = when (status) {
                is ActiveBudgetCheck.Status.Checked -> when {
                    status.budgetReady -> LaunchDestination.Main
                    !canOfferInitialAuth || mode == AppMode.OfflineFree -> LaunchDestination.BudgetSetup
                    session == AuthSession.Loading -> return@collect
                    session is AuthSession.Authenticated -> LaunchDestination.BudgetSetup
                    else -> LaunchDestination.Auth
                }
                is ActiveBudgetCheck.Status.Failed -> if (mode == AppMode.OfflineFree) {
                    LaunchDestination.BudgetSetup
                } else {
                    LaunchDestination.Auth
                }
                is ActiveBudgetCheck.Status.Checking -> return@collect
            }
            if (status is ActiveBudgetCheck.Status.Checked && destination != LaunchDestination.Auth) {
                canOfferInitialAuth = false
            }
            launchEffects.emit(LaunchEffect(destination, status))
        }
    }
}
