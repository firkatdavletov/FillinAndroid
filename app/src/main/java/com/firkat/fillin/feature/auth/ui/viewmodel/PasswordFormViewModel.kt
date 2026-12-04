package com.firkat.fillin.feature.auth.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.firkat.fillin.feature.auth.domain.AuthError
import com.firkat.fillin.feature.auth.domain.AuthFailure
import com.firkat.fillin.feature.auth.domain.AuthRepository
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

internal enum class RegistrationStep { Password, CreatingAccount, SendingEmail, RetryEmail, EmailSent }

internal data class PasswordFormState(
    val password: String = "",
    val error: PasswordFormError? = null,
    val registrationStep: RegistrationStep = RegistrationStep.Password,
    val firebaseError: AuthError? = null
)

internal class PasswordFormViewModel(
    private val mode: PasswordFormMode,
    private val email: String,
    private val repository: AuthRepository
) : ViewModel() {
    private val mutableState = MutableStateFlow(PasswordFormState())
    val state = mutableState.asStateFlow()
    private val emailConfirmationChannel = Channel<Unit>(Channel.BUFFERED)
    val emailConfirmation = emailConfirmationChannel.receiveAsFlow()

    fun onPasswordChanged(
        password: String
    ) {
        mutableState.update { it.copy(password = password, error = null) }
    }

    fun onSubmit(): Boolean {
        when (state.value.registrationStep) {
            RegistrationStep.Password -> Unit
            RegistrationStep.RetryEmail -> {
                submitRegistration()
                return true
            }
            else -> return false
        }

        val password = state.value.password
        val error = when {
            password.isEmpty() -> PasswordFormError.Required
            mode == PasswordFormMode.Registration && password.length < MIN_REGISTRATION_PASSWORD_LENGTH ->
                PasswordFormError.TooShort
            else -> null
        }
        mutableState.update { it.copy(error = error) }
        if (error != null) return false
        if (mode == PasswordFormMode.Registration) submitRegistration(password)
        return true
    }

    private fun submitRegistration(
        password: String? = null
    ) {
        val step = if (password != null) RegistrationStep.CreatingAccount else RegistrationStep.SendingEmail
        mutableState.update { it.copy(registrationStep = step, firebaseError = null) }
        viewModelScope.launch {
            try {
                if (password != null) {
                    repository.register(email, password)
                    mutableState.update { it.copy(registrationStep = RegistrationStep.SendingEmail) }
                }
                repository.sendVerification()
                mutableState.update { it.copy(registrationStep = RegistrationStep.EmailSent) }
                emailConfirmationChannel.send(Unit)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutableState.update {
                    val retryStep = if (it.registrationStep == RegistrationStep.SendingEmail) {
                        RegistrationStep.RetryEmail
                    } else {
                        RegistrationStep.Password
                    }
                    it.copy(
                        registrationStep = retryStep,
                        firebaseError = (failure as? AuthFailure)?.error ?: AuthError.SignInFailed
                    )
                }
            }
        }
    }
}
