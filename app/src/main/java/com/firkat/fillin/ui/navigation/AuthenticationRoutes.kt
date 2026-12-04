package com.firkat.fillin.ui.navigation

import androidx.navigation3.runtime.NavKey
import com.firkat.fillin.feature.auth.ui.viewmodel.PasswordFormMode
import kotlinx.serialization.Serializable

// Navigation 3 saves the fully qualified class names of Android back stack keys.
@Serializable
internal data object AuthWelcome : NavKey

@Serializable
internal data object AuthInputEmail : NavKey

@Serializable
internal data class AuthInputPassword(val email: String, val mode: PasswordFormMode = PasswordFormMode.SignIn) : NavKey

// Retained for previously saved authentication back stacks.
@Serializable
internal data class AuthRegistration(val email: String) : NavKey

@Serializable
internal data class AuthEmailConfirmation(val email: String) : NavKey
