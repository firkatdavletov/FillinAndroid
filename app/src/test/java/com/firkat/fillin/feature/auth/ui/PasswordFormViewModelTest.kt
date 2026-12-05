package com.firkat.fillin.feature.auth.ui

import com.firkat.fillin.feature.auth.domain.AuthError
import com.firkat.fillin.feature.auth.domain.AuthFailure
import com.firkat.fillin.feature.auth.domain.AuthRepository
import com.firkat.fillin.feature.auth.domain.AuthSession
import com.firkat.fillin.feature.auth.domain.AuthUser
import com.firkat.fillin.feature.auth.ui.viewmodel.PasswordFormDestination
import com.firkat.fillin.feature.auth.ui.viewmodel.PasswordFormError
import com.firkat.fillin.feature.auth.ui.viewmodel.PasswordFormMode
import com.firkat.fillin.feature.auth.ui.viewmodel.PasswordFormStep
import com.firkat.fillin.feature.auth.ui.viewmodel.PasswordFormViewModel
import com.firkat.fillin.feature.auth.ui.viewmodel.PasswordResetStep
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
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
class PasswordFormViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val email = "new@example.test"
    private val user = AuthUser("uid", null, email, setOf("password"), emailVerified = false)
    private var resultSession: AuthSession = AuthSession.EmailVerificationRequired(user)
    private var signInAction: suspend () -> Unit = {}
    private var createError: AuthError? = null
    private var sendError: AuthError? = null
    private val resetRequests = mutableListOf<String>()
    private var resetAction: suspend () -> Unit = {}
    private val signIns = mutableListOf<Pair<String, String>>()
    private val registrations = mutableListOf<Pair<String, String>>()
    private var sent = 0
    private val repository = object : AuthRepository {
        override val session = MutableStateFlow<AuthSession>(AuthSession.Anonymous)
        override suspend fun signInWithGoogle(
            idToken: String
        ) = error("Unexpected sign-in")
        override suspend fun signOut() = error("Unexpected sign-out")

        override suspend fun signInWithEmail(
            email: String,
            password: String
        ) {
            signIns += email to password
            signInAction()
            session.value = resultSession
        }

        override suspend fun register(
            email: String,
            password: String
        ) {
            registrations += email to password
            createError?.let { throw AuthFailure(it) }
            session.value = resultSession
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
    ) = PasswordFormViewModel(mode, email, repository) { address ->
        resetRequests += address
        resetAction()
    }

    @Test
    fun passwordResetUsesEnteredEmailAndIgnoresRepeatedTapsWhileSending() = runTest(dispatcher) {
        val pending = CompletableDeferred<Unit>()
        resetAction = { pending.await() }
        val model = model(PasswordFormMode.SignIn)
        val destinations = mutableListOf<PasswordFormDestination>()
        backgroundScope.launch { model.navigation.toList(destinations) }

        model.onForgotPassword()
        model.onPasswordResetSubmitted()
        model.onPasswordResetSubmitted()
        model.onPasswordResetDismissed()
        model.onForgotPassword()
        model.onPasswordResetSubmitted()
        runCurrent()

        assertTrue(model.state.value.isPasswordResetVisible)
        assertEquals(PasswordResetStep.Sending, model.state.value.passwordResetStep)
        assertEquals(listOf(email), resetRequests)
        assertEquals("", model.state.value.password)
        pending.complete(Unit)
        runCurrent()

        assertEquals(PasswordResetStep.Sent, model.state.value.passwordResetStep)
        assertTrue(destinations.isEmpty())
        model.onPasswordResetDismissed()
        assertFalse(model.state.value.isPasswordResetVisible)
    }

    @Test
    fun passwordResetFailureRequiresManualRetry() = runTest(dispatcher) {
        resetAction = { throw AuthFailure(AuthError.Network) }
        val model = model(PasswordFormMode.SignIn)
        model.onForgotPassword()
        model.onPasswordResetSubmitted()
        runCurrent()

        assertTrue(model.state.value.isPasswordResetVisible)
        assertEquals(PasswordResetStep.Failed(AuthError.Network), model.state.value.passwordResetStep)
        assertEquals(listOf(email), resetRequests)

        resetAction = {}
        model.onPasswordResetSubmitted()
        runCurrent()

        assertEquals(listOf(email, email), resetRequests)
        assertEquals(PasswordResetStep.Sent, model.state.value.passwordResetStep)
    }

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
        assertEquals(listOf(email to "a"), signIns)
        assertTrue(registrations.isEmpty())
        assertEquals(0, sent)
    }

    @Test
    fun successfulAuthenticationRoutesToConfirmationOnceForPendingEmail() = runTest(dispatcher) {
        for (mode in PasswordFormMode.entries) {
            val model = model(mode)
            val destinations = mutableListOf<PasswordFormDestination>()
            val collector = backgroundScope.launch { model.navigation.toList(destinations) }

            model.onPasswordChanged("long password")
            assertTrue(model.onSubmit())
            runCurrent()

            assertEquals(listOf(PasswordFormDestination.EmailConfirmation), destinations)
            collector.cancel()
        }
    }

    @Test
    fun successfulAuthenticationWithVerifiedEmailContinuesWithAccount() = runTest(dispatcher) {
        resultSession = AuthSession.Authenticated(user.copy(emailVerified = true))
        for (mode in PasswordFormMode.entries) {
            val model = model(mode)
            val destinations = mutableListOf<PasswordFormDestination>()
            val collector = backgroundScope.launch { model.navigation.toList(destinations) }

            model.onPasswordChanged("long password")
            assertTrue(model.onSubmit())
            runCurrent()

            assertEquals(resultSession, repository.session.value)
            assertEquals(listOf(PasswordFormDestination.Account), destinations)
            collector.cancel()
        }
    }

    @Test
    fun signInFailureCanBeRetriedAndConcurrentSubmissionsAreIgnored() = runTest(dispatcher) {
        val firstAttempt = CompletableDeferred<Unit>()
        signInAction = { firstAttempt.await() }
        repository.session.value = AuthSession.EmailVerificationRequired(user)
        val model = model(PasswordFormMode.SignIn)
        val destinations = mutableListOf<PasswordFormDestination>()
        backgroundScope.launch { model.navigation.toList(destinations) }
        model.onPasswordChanged("a")
        assertTrue(model.onSubmit())
        runCurrent()

        assertFalse(model.onSubmit())
        assertEquals(1, signIns.size)
        assertTrue(destinations.isEmpty())
        firstAttempt.completeExceptionally(AuthFailure(AuthError.InvalidCredential))
        runCurrent()

        assertEquals(PasswordFormStep.Password, model.state.value.step)
        assertEquals(AuthError.InvalidCredential, model.state.value.firebaseError)
        assertTrue(destinations.isEmpty())
        signInAction = {}
        assertTrue(model.onSubmit())
        runCurrent()

        assertEquals(2, signIns.size)
        assertNull(model.state.value.firebaseError)
        assertEquals(listOf(PasswordFormDestination.EmailConfirmation), destinations)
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
        assertEquals(PasswordFormStep.EmailSent, model.state.value.step)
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
        assertEquals(PasswordFormStep.Password, model.state.value.step)
        assertEquals(0, sent)
    }

    @Test
    fun failedVerificationRetriesOnlyEmail() = runTest(dispatcher) {
        sendError = AuthError.Network
        val model = model(PasswordFormMode.Registration)
        val destinations = mutableListOf<PasswordFormDestination>()
        backgroundScope.launch { model.navigation.toList(destinations) }
        model.onPasswordChanged("long password")
        model.onSubmit()
        runCurrent()

        assertEquals(PasswordFormStep.RetryEmail, model.state.value.step)
        assertEquals(AuthError.Network, model.state.value.firebaseError)
        assertTrue(destinations.isEmpty())
        sendError = null
        assertTrue(model.onSubmit())
        assertFalse(model.onSubmit())
        runCurrent()

        assertEquals(listOf(email to "long password"), registrations)
        assertEquals(2, sent)
        assertEquals(PasswordFormStep.EmailSent, model.state.value.step)
        assertNull(model.state.value.firebaseError)
        assertEquals(listOf(PasswordFormDestination.EmailConfirmation), destinations)
    }
}
