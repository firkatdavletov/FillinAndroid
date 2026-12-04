package com.firkat.fillin.feature.auth.ui.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable

internal const val MIN_REGISTRATION_PASSWORD_LENGTH = 12

@Serializable
internal enum class PasswordFormMode { SignIn, Registration }

internal enum class PasswordFormError { Required, TooShort }

internal data class PasswordFormState(
    val password: String = "",
    val error: PasswordFormError? = null
)

internal class PasswordFormViewModel(private val mode: PasswordFormMode) : ViewModel() {
    private val mutableState = MutableStateFlow(PasswordFormState())
    val state = mutableState.asStateFlow()

    fun onPasswordChanged(
        password: String
    ) {
        mutableState.update { it.copy(password = password, error = null) }
    }

    fun onSubmit(): Boolean {
        val password = state.value.password
        val error = when {
            password.isEmpty() -> PasswordFormError.Required
            mode == PasswordFormMode.Registration && password.length < MIN_REGISTRATION_PASSWORD_LENGTH ->
                PasswordFormError.TooShort
            else -> null
        }
        mutableState.update { it.copy(error = error) }
        return error == null
    }
}
