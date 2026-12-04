package com.firkat.fillin.feature.auth.ui

import com.firkat.fillin.feature.auth.ui.viewmodel.PasswordFormError
import com.firkat.fillin.feature.auth.ui.viewmodel.PasswordFormMode
import com.firkat.fillin.feature.auth.ui.viewmodel.PasswordFormViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordFormViewModelTest {
    @Test
    fun emptyPasswordIsRequiredInBothModes() {
        PasswordFormMode.entries.forEach { mode ->
            val model = PasswordFormViewModel(mode)

            assertFalse(model.onSubmit())
            assertEquals(PasswordFormError.Required, model.state.value.error)
        }
    }

    @Test
    fun signInAcceptsAShortNonEmptyPassword() {
        val model = PasswordFormViewModel(PasswordFormMode.SignIn)
        model.onPasswordChanged("a")

        assertTrue(model.onSubmit())
        assertNull(model.state.value.error)
        assertEquals("a", model.state.value.password)
    }

    @Test
    fun registrationRejectsElevenCharactersAndAcceptsTwelveWithoutTrimming() {
        val model = PasswordFormViewModel(PasswordFormMode.Registration)
        model.onPasswordChanged("12345678901")

        assertFalse(model.onSubmit())
        assertEquals(PasswordFormError.TooShort, model.state.value.error)

        model.onPasswordChanged("12345678901 ")
        assertTrue(model.onSubmit())
        assertNull(model.state.value.error)
        assertEquals("12345678901 ", model.state.value.password)
    }

    @Test
    fun editingClearsThePreviousErrorBeforeTheNextSubmit() {
        val model = PasswordFormViewModel(PasswordFormMode.Registration)
        model.onSubmit()
        model.onPasswordChanged("short")

        assertNull(model.state.value.error)
        assertFalse(model.onSubmit())
        assertEquals(PasswordFormError.TooShort, model.state.value.error)
    }
}
