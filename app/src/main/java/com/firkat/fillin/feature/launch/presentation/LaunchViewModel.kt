package com.firkat.fillin.feature.launch.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.firkat.fillin.feature.appaccess.domain.AppAccess
import com.firkat.fillin.feature.appaccess.domain.AppMode
import com.firkat.fillin.feature.auth.domain.AuthRepository
import com.firkat.fillin.feature.auth.domain.AuthSession
import com.firkat.fillin.feature.budgetsetup.domain.ActiveBudgetReadiness
import com.firkat.fillin.feature.launch.domain.LocalBudgetRestorer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal enum class LaunchDestination { Main, Auth, BudgetSetup }

internal class LaunchAttempt(val session: AuthSession)

internal sealed interface LaunchState {
    data object WaitingForAccess : LaunchState

    sealed interface CheckingBudget : LaunchState {
        val attempt: LaunchAttempt
    }

    data class Loading(override val attempt: LaunchAttempt) : CheckingBudget
    data class Failed(override val attempt: LaunchAttempt) : CheckingBudget
    data class Ready(
        override val attempt: LaunchAttempt,
        val destination: LaunchDestination
    ) : CheckingBudget
}

class LaunchViewModel(
    private val auth: AuthRepository,
    private val localBudget: LocalBudgetRestorer,
    private val budgetReadiness: ActiveBudgetReadiness,
    private val access: AppAccess
) : ViewModel() {
    private val launchState = MutableStateFlow<LaunchState>(LaunchState.WaitingForAccess)
    internal val state = launchState.asStateFlow()
    private val retries = MutableStateFlow(0)
    private var observer: Job? = null

    internal fun start() {
        if (observer != null) return
        observer = viewModelScope.launch { observeBudget() }
    }

    internal fun retry() {
        if (state.value is LaunchState.Failed) retries.update { it + 1 }
    }

    private suspend fun observeBudget() {
        access.initialized.first { it }
        var previousSession: AuthSession? = null
        var hasResolved = false
        var returningToLocal = false
        combine(auth.session, retries, ::Pair).collectLatest { (session, _) ->
            val previousState = state.value
            val signedOut = previousSession is AuthSession.Authenticated && session !is AuthSession.Authenticated
            previousSession = session
            if (signedOut) returningToLocal = true
            // A returning user goes back to local setup if their device has no ready budget.
            val offerAuth = !hasResolved && !returningToLocal
            val attempt = LaunchAttempt(session)
            launchState.value = LaunchState.Loading(attempt)
            try {
                if (session !is AuthSession.Authenticated &&
                    (!hasResolved || signedOut || previousState is LaunchState.Failed)
                ) {
                    localBudget.restoreCreatedBudget()
                }
                // Keep the same readiness subscription after launch so setup and account changes use the same source.
                combine(budgetReadiness.observe().distinctUntilChanged(), access.mode, ::Pair)
                    .collect { (ready, mode) ->
                        currentCoroutineContext().ensureActive()
                        if (auth.session.value != session) return@collect
                        val destination = when {
                            ready -> LaunchDestination.Main
                            !offerAuth || mode == AppMode.OfflineFree -> LaunchDestination.BudgetSetup
                            session == AuthSession.Loading -> return@collect
                            session is AuthSession.Authenticated -> LaunchDestination.BudgetSetup
                            else -> LaunchDestination.Auth
                        }
                        hasResolved = true
                        launchState.value = LaunchState.Ready(attempt, destination)
                    }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                currentCoroutineContext().ensureActive()
                if (auth.session.value == session) launchState.value = LaunchState.Failed(attempt)
            }
        }
    }
}
