package com.firkat.fillin.feature.launch

import androidx.lifecycle.ViewModelStore
import com.firkat.fillin.feature.appaccess.domain.AppAccess
import com.firkat.fillin.feature.appaccess.domain.AppMode
import com.firkat.fillin.feature.auth.domain.AuthRepository
import com.firkat.fillin.feature.auth.domain.AuthSession
import com.firkat.fillin.feature.auth.domain.AuthUser
import com.firkat.fillin.feature.budgetsetup.domain.ActiveBudgetReadiness
import com.firkat.fillin.feature.launch.domain.LocalBudgetRestorer
import com.firkat.fillin.feature.launch.presentation.LaunchDestination
import com.firkat.fillin.feature.launch.presentation.LaunchState
import com.firkat.fillin.feature.launch.presentation.LaunchViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LaunchViewModelTest {
    private val models = ViewModelStore()
    private val auth = FakeAuth()
    private val access = object : AppAccess {
        override val initialized = MutableStateFlow(true)
        override val mode = MutableStateFlow(AppMode.InternalFull)
    }
    private val ready = MutableStateFlow(false)

    @Before fun setup() = Dispatchers.setMain(StandardTestDispatcher())

    @After fun cleanup() {
        models.clear()
        Dispatchers.resetMain()
    }

    @Test fun `waiting for cached access delays the budget check`() = runTest {
        access.initialized.value = false
        var reads = 0
        val model = model {
            reads++
            false
        }
        runCurrent()
        assertEquals(LaunchState.WaitingForAccess, model.state.value)
        assertEquals(0, reads)
        access.initialized.value = true
        runCurrent()
        assertEquals(LaunchDestination.Auth, model.destination)
        assertEquals(1, reads)
    }

    @Test fun `guest with a ready local budget opens Main while Firebase is loading`() = runTest {
        auth.session.value = AuthSession.Loading
        ready.value = true
        val model = model { true }
        runCurrent()
        assertEquals(LaunchDestination.Main, model.destination)
    }

    @Test fun `empty device waits for Firebase before offering Auth in InternalFull`() = runTest {
        auth.session.value = AuthSession.Loading
        val model = model { false }
        runCurrent()
        assertTrue(model.state.value is LaunchState.Loading)
        auth.session.value = AuthSession.Anonymous
        runCurrent()
        assertEquals(LaunchDestination.Auth, model.destination)
    }

    @Test fun `empty device goes straight to setup in OfflineFree`() = runTest {
        access.mode.value = AppMode.OfflineFree
        auth.session.value = AuthSession.Loading
        val model = model { false }
        runCurrent()
        assertEquals(LaunchDestination.BudgetSetup, model.destination)
    }

    @Test fun `authenticated session uses account readiness to select setup or Main`() = runTest {
        auth.session.value = ACCOUNT
        val model = model { error("An authenticated user does not need a device budget lookup") }
        runCurrent()
        assertEquals(LaunchDestination.BudgetSetup, model.destination)
        ready.value = true
        runCurrent()
        assertEquals(LaunchDestination.Main, model.destination)
    }

    @Test fun `restored account cancels the guest budget check`() = runTest {
        val localResult = CompletableDeferred<Boolean>()
        var completedGuestCheck = false
        val model = model(readiness = ActiveBudgetReadiness { flowOf(true) }) {
            localResult.await().also { completedGuestCheck = true }
        }
        runCurrent()
        assertTrue(model.state.value is LaunchState.Loading)
        auth.session.value = ACCOUNT
        runCurrent()
        localResult.complete(false)
        runCurrent()
        assertEquals(LaunchDestination.Main, model.destination)
        assertEquals(ACCOUNT, (model.state.value as LaunchState.Ready).attempt.session)
        assertFalse(completedGuestCheck)
    }

    @Test fun `storage error can recover after the user sets up a budget`() = runTest {
        var reads = 0
        val model = model {
            if (++reads == 1) error("Could not read budget")
            ready.value = true
            true
        }
        runCurrent()
        assertTrue(model.state.value is LaunchState.Failed)
        model.recheckAfterSetup()
        runCurrent()
        assertEquals(LaunchDestination.Main, model.destination)
        assertEquals(2, reads)
    }

    private val LaunchViewModel.destination get() = (state.value as LaunchState.Ready).destination

    private fun model(
        readiness: ActiveBudgetReadiness = ActiveBudgetReadiness { ready },
        restore: suspend () -> Boolean
    ) = LaunchViewModel(auth, LocalBudgetRestorer { restore() }, readiness, access).also { model ->
        models.put("launch", model)
        model.start()
    }

    private class FakeAuth : AuthRepository {
        override val session = MutableStateFlow<AuthSession>(AuthSession.Anonymous)
        override suspend fun signInWithGoogle(idToken: String) = error("Unused")
        override suspend fun signOut() = error("Unused")
    }

    private companion object {
        val ACCOUNT = AuthSession.Authenticated(AuthUser("account", null, null))
    }
}
