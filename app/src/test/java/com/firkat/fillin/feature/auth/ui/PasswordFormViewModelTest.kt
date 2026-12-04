package com.firkat.fillin.feature.auth.ui

import com.firkat.fillin.feature.auth.domain.AuthError
import com.firkat.fillin.feature.auth.domain.AuthFailure
import com.firkat.fillin.feature.auth.domain.AuthRepository
import com.firkat.fillin.feature.auth.domain.AuthSession
import com.firkat.fillin.feature.auth.ui.viewmodel.PasswordFormError
import com.firkat.fillin.feature.auth.ui.viewmodel.PasswordFormMode
import com.firkat.fillin.feature.auth.ui.viewmodel.PasswordFormViewModel
import com.firkat.fillin.feature.auth.ui.viewmodel.RegistrationStep
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PasswordFormViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val email = "new@example.test"
    private var createError: AuthError? = null
    private var sendError: AuthError? = null
    private val registrations = mutableListOf<Pair<String, String>>()
    private var sent = 0
    private val repository = object : AuthRepository {
        override val session = MutableStateFlow<AuthSession>(AuthSession.Anonymous)
        override suspend fun signInWithGoogle(
            idToken: String
        ) = error("Unexpected sign-in")
        override suspend fun signOut() = error("Unexpected sign-out")

        override suspend fun register(
            email: String,
            password: String
        ) {
            registrations += email to password
            createError?.let { throw AuthFailure(it) }
        }

        override suspend fun sendVerification() {
            sent++
            sendError?.let { throw AuthFailure(it) }
        }
    }

    @Before fun setup() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    private fun model(
        mode: PasswordFormMode
    ) = PasswordFormViewModel(mode, email, repository)

    @Test
    fun emptyPasswordIsRequiredInBothModes() {
        PasswordFormMode.entries.forEach { mode ->
            val model = model(mode)

            assertFalse(model.onSubmit())
            assertEquals(PasswordFormError.Required, model.state.value.error)
        }
    }

    @Test
    fun signInAcceptsAShortNonEmptyPassword() {
        val model = model(PasswordFormMode.SignIn)
        model.onPasswordChanged("a")

        assertTrue(model.onSubmit())
        assertNull(model.state.value.error)
        assertEquals("a", model.state.value.password)
        dispatcher.scheduler.runCurrent()
        assertTrue(registrations.isEmpty())
        assertEquals(0, sent)
    }

    @Test
    fun registrationRejectsElevenCharactersAndAcceptsTwelveWithoutTrimming() {
        val model = model(PasswordFormMode.Registration)
        model.onPasswordChanged("12345678901")

        assertFalse(model.onSubmit())
        assertEquals(PasswordFormError.TooShort, model.state.value.error)

        model.onPasswordChanged("12345678901 ")
        assertTrue(model.onSubmit())
        assertNull(model.state.value.error)
        assertFalse(model.onSubmit())
        dispatcher.scheduler.runCurrent()
        assertEquals(listOf(email to "12345678901 "), registrations)
        assertEquals(1, sent)
        assertEquals(RegistrationStep.EmailSent, model.state.value.registrationStep)
        assertEquals("12345678901 ", model.state.value.password)
        assertFalse(model.onSubmit())
    }

    @Test
    fun editingClearsThePreviousErrorBeforeTheNextSubmit() {
        val model = model(PasswordFormMode.Registration)
        model.onSubmit()
        model.onPasswordChanged("short")

        assertNull(model.state.value.error)
        assertFalse(model.onSubmit())
        assertEquals(PasswordFormError.TooShort, model.state.value.error)
    }

    @Test
    fun failedRegistrationRecordsErrorAndSkipsEmail() {
        createError = AuthError.EmailInUse
        val model = model(PasswordFormMode.Registration)
        model.onPasswordChanged("long password")
        model.onSubmit()
        dispatcher.scheduler.runCurrent()

        assertEquals(AuthError.EmailInUse, model.state.value.firebaseError)
        assertEquals(RegistrationStep.Password, model.state.value.registrationStep)
        assertEquals(0, sent)
    }

    @Test
    fun failedVerificationRetriesOnlyEmail() {
        sendError = AuthError.Network
        val model = model(PasswordFormMode.Registration)
        model.onPasswordChanged("long password")
        model.onSubmit()
        dispatcher.scheduler.runCurrent()

        assertEquals(RegistrationStep.RetryEmail, model.state.value.registrationStep)
        assertEquals(AuthError.Network, model.state.value.firebaseError)
        sendError = null
        assertTrue(model.onSubmit())
        assertFalse(model.onSubmit())
        dispatcher.scheduler.runCurrent()

        assertEquals(listOf(email to "long password"), registrations)
        assertEquals(2, sent)
        assertEquals(RegistrationStep.EmailSent, model.state.value.registrationStep)
        assertNull(model.state.value.firebaseError)
    }
}
