package com.firkat.fillin.feature.budgetsetup.domain

import com.firkat.fillin.feature.appaccess.domain.AppAccess
import com.firkat.fillin.feature.appaccess.domain.AppMode
import com.firkat.fillin.feature.auth.domain.AuthRepository
import com.firkat.fillin.feature.auth.domain.AuthSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update

class ActiveBudgetCheck(
    private val auth: AuthRepository,
    private val localBudget: LocalBudgetRestorer,
    private val readiness: ActiveBudgetReadiness,
    private val access: AppAccess,
    scope: CoroutineScope
) {
    internal class Attempt(val session: AuthSession, val hasSignedOut: Boolean)

    internal sealed interface Status {
        val attempt: Attempt

        data class Checking(override val attempt: Attempt) : Status
        data class Checked(override val attempt: Attempt, val budgetReady: Boolean) : Status
        data class Failed(override val attempt: Attempt) : Status
    }

    private val rechecks = MutableStateFlow(0)
    internal val status: StateFlow<Status?> = observe().stateIn(
        scope,
        SharingStarted.WhileSubscribed(replayExpirationMillis = 0),
        null
    )

    internal fun recheckAfterSetup() {
        if (status.value is Status.Failed) rechecks.update { it + 1 }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observe() = flow<Status> {
        access.initialized.first { it }
        var previousSession: AuthSession? = null
        var hasCheckedBudget = false
        var hasSignedOut = false
        var failed = false
        emitAll(
            combine(auth.session, rechecks, ::Pair).transformLatest { (session, _) ->
                val retrying = failed
                failed = false
                val signedOut = previousSession is AuthSession.Authenticated && session !is AuthSession.Authenticated
                previousSession = session
                if (signedOut) hasSignedOut = true
                val attempt = Attempt(session, hasSignedOut)
                emit(Status.Checking(attempt))
                try {
                    if (session !is AuthSession.Authenticated && (!hasCheckedBudget || signedOut || retrying)) {
                        localBudget.restoreCreatedBudget()
                    }
                    combine(readiness.observe().distinctUntilChanged(), access.mode, ::Pair).collect { (ready, mode) ->
                        currentCoroutineContext().ensureActive()
                        if (auth.session.value != session) return@collect
                        if (ready || mode == AppMode.OfflineFree || session != AuthSession.Loading || hasSignedOut) {
                            hasCheckedBudget = true
                        }
                        emit(Status.Checked(attempt, ready))
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    currentCoroutineContext().ensureActive()
                    if (auth.session.value == session) {
                        failed = true
                        emit(Status.Failed(attempt))
                    }
                }
            }
        )
    }
}
