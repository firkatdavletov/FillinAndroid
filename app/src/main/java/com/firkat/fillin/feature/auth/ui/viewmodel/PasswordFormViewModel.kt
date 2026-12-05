package com.firkat.fillin.feature.auth.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.firkat.fillin.feature.auth.domain.AuthError
import com.firkat.fillin.feature.auth.domain.AuthFailure
import com.firkat.fillin.feature.auth.domain.AuthRepository
import com.firkat.fillin.feature.auth.domain.AuthSession
import com.firkat.fillin.feature.auth.domain.PasswordResetRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

internal const val MIN_REGISTRATION_PASSWORD_LENGTH = 12

@Serializable
internal enum class PasswordFormMode { SignIn, Registration }

internal enum class PasswordFormError { Required, TooShort }

internal enum class PasswordFormDestination { EmailConfirmation, Account }

internal sealed interface PasswordResetStep {
    data object Ready : PasswordResetStep
    data object Sending : PasswordResetStep
    data object Sent : PasswordResetStep
    data class Failed(val error: AuthError) : PasswordResetStep
}

internal enum class PasswordFormStep {
    Password, SubmittingPassword, SendingEmail, RetryEmail, EmailSent;

    val canSubmit: Boolean get() = this == Password || this == RetryEmail
}

internal data class PasswordFormState(
    val password: String = "",
    val error: PasswordFormError? = null,
    val step: PasswordFormStep = PasswordFormStep.Password,
    val firebaseError: AuthError? = null,
    val isPasswordResetVisible: Boolean = false,
    val passwordResetStep: PasswordResetStep = PasswordResetStep.Ready
)

internal class PasswordFormViewModel(
    private val mode: PasswordFormMode,
    private val email: String,
    private val repository: AuthRepository,
    private val passwordResetRepository: PasswordResetRepository
) : ViewModel() {
    private val mutableState = MutableStateFlow(PasswordFormState())
    val state = mutableState.asStateFlow()
    private val navigationChannel = Channel<PasswordFormDestination>(Channel.BUFFERED)
    val navigation = navigationChannel.receiveAsFlow()

    fun onPasswordChanged(
        password: String
    ) {
        mutableState.update { it.copy(password = password, error = null, firebaseError = null) }
    }

    fun onSubmit(): Boolean {
        val current = state.value
        if (!current.step.canSubmit || current.isPasswordResetVisible) return false
        if (current.step == PasswordFormStep.RetryEmail) {
            submit(PasswordFormStep.SendingEmail, repository::sendVerification)
            return true
        }

        val password = current.password
        val error = when {
            password.isEmpty() -> PasswordFormError.Required
            mode == PasswordFormMode.Registration && password.length < MIN_REGISTRATION_PASSWORD_LENGTH ->
                PasswordFormError.TooShort
            else -> null
        }
        mutableState.update { it.copy(error = error) }
        if (error != null) return false
        submit(PasswordFormStep.SubmittingPassword) {
            when (mode) {
                PasswordFormMode.SignIn -> repository.signInWithEmail(email, password)
                PasswordFormMode.Registration -> {
                    repository.register(email, password)
                    mutableState.update { it.copy(step = PasswordFormStep.SendingEmail) }
                    repository.sendVerification()
                }
            }
        }
        return true
    }

    fun onForgotPassword() {
        val current = state.value
        if (mode != PasswordFormMode.SignIn || !current.step.canSubmit || current.isPasswordResetVisible) return
        val step = if (current.passwordResetStep == PasswordResetStep.Sending) {
            PasswordResetStep.Sending
        } else {
            PasswordResetStep.Ready
        }
        mutableState.update { it.copy(isPasswordResetVisible = true, passwordResetStep = step) }
    }

    fun onPasswordResetDismissed() {
        mutableState.update { it.copy(isPasswordResetVisible = false) }
    }

    fun onPasswordResetSubmitted() {
        val current = state.value
        if (!current.isPasswordResetVisible) return
        when (current.passwordResetStep) {
            PasswordResetStep.Sending, PasswordResetStep.Sent -> return
            PasswordResetStep.Ready, is PasswordResetStep.Failed -> Unit
        }

        mutableState.update { it.copy(passwordResetStep = PasswordResetStep.Sending) }
        viewModelScope.launch {
            val result = try {
                passwordResetRepository.requestReset(email)
                PasswordResetStep.Sent
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: AuthFailure) {
                PasswordResetStep.Failed(failure.error)
            }
            mutableState.update { it.copy(passwordResetStep = result) }
        }
    }

    private fun submit(
        step: PasswordFormStep,
        action: suspend () -> Unit
    ) {
        mutableState.update { it.copy(step = step, firebaseError = null) }
        viewModelScope.launch {
            try {
                action()
                when (repository.session.value) {
                    is AuthSession.EmailVerificationRequired ->
                        navigationChannel.send(PasswordFormDestination.EmailConfirmation)
                    is AuthSession.Authenticated -> navigationChannel.send(PasswordFormDestination.Account)
                    else -> Unit
                }
                val completedStep = when (mode) {
                    PasswordFormMode.SignIn -> PasswordFormStep.Password
                    PasswordFormMode.Registration -> PasswordFormStep.EmailSent
                }
                mutableState.update { it.copy(step = completedStep) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutableState.update {
                    val retryStep = if (it.step == PasswordFormStep.SendingEmail) {
                        PasswordFormStep.RetryEmail
                    } else {
                        PasswordFormStep.Password
                    }
                    it.copy(
                        step = retryStep,
                        firebaseError = (failure as? AuthFailure)?.error ?: AuthError.SignInFailed
                    )
                }
            }
        }
    }
}
