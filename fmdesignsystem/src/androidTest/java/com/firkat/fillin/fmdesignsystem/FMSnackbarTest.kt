package com.firkat.fillin.fmdesignsystem

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FMSnackbarTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun variantsDrawTheirStatusStripeAtTheLogicalStart() {
        compose.setContent {
            FMTheme {
                Column {
                    FMSnackbar("Ошибка", FMSnackbarType.Error, Modifier.testTag("error"))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        FMSnackbar("Успех", FMSnackbarType.Success, Modifier.testTag("success"))
                    }
                }
            }
        }

        val error = compose.onNodeWithTag("error").assertHeightIsEqualTo(56.dp).captureToImage().toPixelMap()
        val success = compose.onNodeWithTag("success").assertHeightIsEqualTo(56.dp).captureToImage().toPixelMap()
        assertEquals(FMTheme.colors.statusError, error[0, error.height / 2])
        assertEquals(FMTheme.colors.border, error[error.width - 1, error.height / 2])
        assertEquals(FMTheme.colors.surfaceError, error[error.width / 2, 8])
        assertEquals(FMTheme.colors.statusSuccess, success[success.width - 1, success.height / 2])
        assertEquals(FMTheme.colors.border, success[0, success.height / 2])
        assertEquals(FMTheme.colors.surfaceSuccess, success[success.width / 2, 8])
    }

    @Test
    fun latestMessageReplacesTheCurrentOneAndRestartsTheTimeout() {
        val state = FMSnackbarHostState()
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalAccessibilityManager provides null) {
                FMTheme {
                    FMSnackbarHost(state)
                }
            }
        }

        compose.runOnIdle { state.showSnackbar("Ошибка", FMSnackbarType.Error) }
        compose.mainClock.advanceTimeBy(2_500)
        compose.onNodeWithText("Ошибка").assertIsDisplayed()

        compose.runOnIdle {
            state.showSnackbar("Повторная ошибка", FMSnackbarType.Error)
            state.showSnackbar("Сохранено", FMSnackbarType.Success)
        }
        compose.mainClock.advanceTimeBy(4_500)
        compose.onNodeWithText("Ошибка").assertDoesNotExist()
        compose.onNodeWithText("Повторная ошибка").assertDoesNotExist()
        compose.onNodeWithText("Сохранено").assertIsDisplayed()

        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("Сохранено").assertDoesNotExist()
    }
}
