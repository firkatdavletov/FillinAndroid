package com.firkat.fillin.feature.auth.ui

import androidx.lifecycle.ViewModelStore
import com.firkat.fillin.feature.auth.domain.ServerAuthError
import com.firkat.fillin.feature.auth.domain.ServerAuthFailure
import com.firkat.fillin.feature.auth.ui.viewmodel.EmailInputError
import com.firkat.fillin.feature.auth.ui.viewmodel.EmailInputNavigation
import com.firkat.fillin.feature.auth.ui.viewmodel.EmailInputViewModel
import com.firkat.fillin.feature.auth.ui.viewmodel.PasswordFormMode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EmailInputViewModelTest {
    private val models = ViewModelStore()

    @Before fun setup() = Dispatchers.setMain(StandardTestDispatcher())

    @After fun cleanup() {
        models.clear()
        Dispatchers.resetMain()
    }

    @Test fun `invalid input skips lookup and editing clears errors`() = runTest {
        val model = EmailInputViewModel { error("Unexpected lookup") }
        models.put("email", model)

        model.onContinue()
        assertEquals(EmailInputError.Required, model.state.value.error)
        model.onEmailChanged("invalid")
        assertNull(model.state.value.error)
        model.onContinue()
        assertEquals(EmailInputError.Invalid, model.state.value.error)
        runCurrent()
    }

    @Test fun `one lookup delivers the trimmed email to the next collector only once`() = runTest {
        val result = CompletableDeferred<Boolean>()
        val requests = mutableListOf<String>()
        val model = EmailInputViewModel {
            requests += it
            result.await()
        }
        models.put("email", model)

        model.onEmailChanged("  user@example.test  ")
        model.onContinue()
        model.onContinue()
        model.onEmailChanged("ignored@example.test")
        runCurrent()
        assertEquals(listOf("user@example.test"), requests)
        assertTrue(model.state.value.checking)
        result.complete(true)
        runCurrent()

        val events = mutableListOf<EmailInputNavigation>()
        val collector = backgroundScope.launch { model.navigation.collect { events += it } }
        runCurrent()
        assertEquals(listOf(EmailInputNavigation("user@example.test", PasswordFormMode.SignIn)), events)
        assertFalse(model.state.value.checking)

        collector.cancel()
        backgroundScope.launch { model.navigation.collect { events += it } }
        runCurrent()
        assertEquals(1, events.size)
    }

    @Test fun `not found opens password entry without showing an error`() = runTest {
        val model = EmailInputViewModel { throw ServerAuthFailure(ServerAuthError.NotFound) }
        models.put("email", model)

        model.onEmailChanged("  user@example.test  ")
        model.onContinue()
        runCurrent()

        val events = mutableListOf<EmailInputNavigation>()
        backgroundScope.launch { model.navigation.collect { events += it } }
        runCurrent()
        assertEquals(listOf(EmailInputNavigation("user@example.test", PasswordFormMode.SignIn)), events)
        assertNull(model.state.value.error)
        assertFalse(model.state.value.checking)
    }

    @Test fun `network failure retains address and retry can return registration`() = runTest {
        var calls = 0
        val model = EmailInputViewModel {
            if (++calls == 1) throw ServerAuthFailure(ServerAuthError.Network)
            false
        }
        models.put("email", model)
        val events = mutableListOf<EmailInputNavigation>()
        backgroundScope.launch { model.navigation.collect { events += it } }

        model.onEmailChanged("new@example.test")
        model.onContinue()
        runCurrent()
        assertEquals(EmailInputError.Network, model.state.value.error)
        assertEquals("new@example.test", model.state.value.email)
        assertFalse(model.state.value.checking)
        assertTrue(events.isEmpty())

        model.onContinue()
        runCurrent()
        assertEquals(listOf(EmailInputNavigation("new@example.test", PasswordFormMode.Registration)), events)
        assertNull(model.state.value.error)
    }
}
