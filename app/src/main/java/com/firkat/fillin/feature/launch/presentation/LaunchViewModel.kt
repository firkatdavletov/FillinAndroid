package com.firkat.fillin.feature.launch.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.firkat.fillin.feature.auth.domain.AuthRepository
import com.firkat.fillin.feature.auth.domain.AuthSession
import com.firkat.fillin.feature.budgetsetup.domain.ActiveBudgetCheck
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

internal sealed interface LaunchDestination {
    data object Main : LaunchDestination
    data object Auth : LaunchDestination
    data class EmailConfirmation(val email: String) : LaunchDestination
    data object CreateFirstAccount : LaunchDestination
}

internal data class LaunchEffect(
    val destination: LaunchDestination,
    val budgetStatus: ActiveBudgetCheck.Status
)

class LaunchViewModel(
    private val auth: AuthRepository,
    private val budgetCheck: ActiveBudgetCheck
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
        budgetCheck.status.collect { status ->
            val session = status?.attempt?.session ?: return@collect
            if (session != auth.session.value) return@collect

            if (status.attempt.hasSignedOut) canOfferInitialAuth = false
            if (status is ActiveBudgetCheck.Status.Checking) return@collect
            val destination = when {
                session is AuthSession.EmailVerificationRequired ->
                    LaunchDestination.EmailConfirmation(session.user.email.orEmpty())
                status is ActiveBudgetCheck.Status.Failed -> LaunchDestination.Auth
                status is ActiveBudgetCheck.Status.Checked && status.budgetReady -> LaunchDestination.Main
                !canOfferInitialAuth -> LaunchDestination.CreateFirstAccount
                session == AuthSession.Loading -> return@collect
                session is AuthSession.Authenticated -> LaunchDestination.CreateFirstAccount
                else -> LaunchDestination.Auth
            }
            if (destination == LaunchDestination.Main || destination == LaunchDestination.CreateFirstAccount) {
                canOfferInitialAuth = false
            }
            launchEffects.emit(LaunchEffect(destination, status))
        }
    }
}
