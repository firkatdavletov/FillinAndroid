package com.firkat.fillin.feature.auth.ui

import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.firkat.fillin.feature.auth.ui.viewmodel.PasswordFormMode
import com.firkat.fillin.ui.navigation.AuthEmailConfirmation
import com.firkat.fillin.ui.navigation.AuthInputEmail
import com.firkat.fillin.ui.navigation.AuthInputPassword
import com.firkat.fillin.ui.navigation.AuthRegistration
import com.firkat.fillin.ui.navigation.AuthWelcome
import com.firkat.fillin.ui.navigation.slideNavigation

@Composable
internal fun AuthenticationFlow(
    confirmationEmail: String?,
    onContinueAsGuest: () -> Unit,
    onContinueWithAccount: () -> Unit,
    onContinueAsGuestFromConfirmation: () -> Unit
) {
    val backStack = if (confirmationEmail == null) {
        rememberNavBackStack(AuthWelcome)
    } else {
        rememberNavBackStack(AuthWelcome, AuthEmailConfirmation(confirmationEmail))
    }
    val popAuthStep: () -> Unit = {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    fun openEmailConfirmation(
        source: NavKey,
        email: String
    ) {
        if (backStack.lastOrNull() == source) backStack.add(AuthEmailConfirmation(email))
    }

    NavDisplay(
        backStack = backStack,
        onBack = popAuthStep,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        transitionSpec = { slideNavigation(SlideDirection.Start) },
        popTransitionSpec = { slideNavigation(SlideDirection.End) },
        predictivePopTransitionSpec = { slideNavigation(SlideDirection.End) },
        entryProvider = entryProvider {
            entry(AuthWelcome) {
                AuthScreen(
                    onContinueAsGuest = onContinueAsGuest,
                    onContinueWithAccount = onContinueWithAccount,
                    onEmailClick = {
                        if (backStack.lastOrNull() == AuthWelcome) backStack.add(AuthInputEmail)
                    }
                )
            }
            entry(AuthInputEmail) {
                InputEmailScreen(
                    navigateToPassword = { email, mode ->
                        if (backStack.lastOrNull() == AuthInputEmail) {
                            backStack.add(AuthInputPassword(email, mode))
                        }
                    }
                )
            }
            entry<AuthInputPassword> { route ->
                PasswordFormScreen(
                    email = route.email,
                    mode = route.mode,
                    onBack = popAuthStep,
                    onEmailConfirmationRequired = { openEmailConfirmation(route, route.email) },
                    onAuthenticated = { if (backStack.lastOrNull() == route) onContinueWithAccount() }
                )
            }
            entry<AuthRegistration> { route ->
                PasswordFormScreen(
                    email = route.email,
                    mode = PasswordFormMode.Registration,
                    onBack = popAuthStep,
                    onEmailConfirmationRequired = { openEmailConfirmation(route, route.email) },
                    onAuthenticated = { if (backStack.lastOrNull() == route) onContinueWithAccount() }
                )
            }
            entry<AuthEmailConfirmation> { route ->
                EmailConfirmationScreen(
                    email = route.email,
                    onBack = popAuthStep,
                    onAuthenticated = { if (backStack.lastOrNull() == route) onContinueWithAccount() },
                    onContinueAsGuest = { if (backStack.lastOrNull() == route) onContinueAsGuestFromConfirmation() }
                )
            }
        }
    )
}
