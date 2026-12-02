package com.firkat.fillin.fmdesignsystem

import android.content.res.Configuration
import android.graphics.drawable.AdaptiveIconDrawable
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FMDesignSystemTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun themeUsesTheFirkMoneyPaletteInLightSystemMode() {
        compose.setContent {
            val lightConfiguration = Configuration(LocalConfiguration.current).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_NO
            }
            CompositionLocalProvider(LocalConfiguration provides lightConfiguration) {
                assertFalse(isSystemInDarkTheme())
                FMTheme {
                    val colors = MaterialTheme.colorScheme
                    assertEquals(Color(0xFF171C20), colors.background)
                    assertEquals(Color(0xFFFF5C35), colors.primary)
                    assertEquals(Color(0xFFF4F6F7), colors.onSurface)
                    assertEquals(FMTheme.typography.button, MaterialTheme.typography.labelLarge)
                }
            }
        }
        compose.waitForIdle()
        assertEquals(44.sp, FMTheme.typography.displayTitle(240.dp).fontSize)
        assertEquals(48.sp, FMTheme.typography.displayTitle(320.dp).fontSize)
        assertEquals(76.sp, FMTheme.typography.displayTitle(840.dp).fontSize)

        val icon = compose.activity.getDrawable(R.mipmap.fm_launcher) as AdaptiveIconDrawable
        assertNotNull(icon.monochrome)
    }

    @Test
    fun allButtonsHandleTouchAndDisabledButtonsIgnoreIt() {
        val actions = mutableListOf<String>()
        val enabled = mutableStateOf(true)
        compose.setContent {
            FMTheme {
                Column {
                    FMPrimaryButton("Google", { actions += "Google" }, enabled = enabled.value)
                    FMOutlinedButton("Email", { actions += "Email" }, enabled = enabled.value)
                    FMTextButton("Гость", { actions += "Гость" }, enabled = enabled.value)
                }
            }
        }
        val labels = listOf("Google", "Email", "Гость")
        for (label in labels) {
            compose.onNodeWithText(label).assertHeightIsEqualTo(56.dp).performTouchInput { click() }
        }
        compose.runOnIdle { enabled.value = false }
        for (label in labels) {
            compose.onNodeWithText(label).assertIsNotEnabled().performTouchInput { click() }
        }
        compose.runOnIdle { assertEquals(labels, actions) }
    }

    @Test
    fun buttonsShareAvailableWidthInARow() {
        compose.setContent {
            FMTheme {
                Row(Modifier.fillMaxWidth()) {
                    FMPrimaryButton("Google", {})
                    FMOutlinedButton("Email", {})
                    FMTextButton("Гость", {})
                }
            }
        }

        for (label in listOf("Google", "Email", "Гость")) {
            compose.onNodeWithText(label).assertIsDisplayed()
        }
    }

    @Test
    fun primaryButtonUsesHoverPressAndKeyboardFocusStyles() {
        var clicks = 0
        compose.setContent {
            FMTheme {
                Surface(Modifier.fillMaxWidth()) {
                    FMPrimaryButton(
                        text = "Продолжить с Google",
                        onClick = { clicks++ },
                        modifier = Modifier.padding(24.dp).fillMaxWidth()
                    )
                }
            }
        }

        val button = compose.onNodeWithText("Продолжить с Google")
        val bounds = button.fetchSemanticsNode().boundsInRoot
        val sampleX = bounds.right.roundToInt() - with(compose.density) { 8.dp.roundToPx() }
        val sampleY = bounds.center.y.roundToInt()
        assertEquals(FMTheme.colors.accent, pixelAt(sampleX, sampleY))

        button.performMouseInput { enter(center) }
        assertEquals(FMTheme.colors.accentHover, pixelAt(sampleX, sampleY))
        button.performMouseInput { exit() }
        button.performTouchInput { down(center) }
        assertEquals(FMTheme.colors.accentPressed, pixelAt(sampleX, sampleY))
        assertEquals(FMTheme.colors.background, pixelAt(sampleX, bounds.top.roundToInt()))
        button.performTouchInput { up() }

        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_TAB)
        button.assertIsFocused()
        val outlineY = bounds.top.roundToInt() - with(compose.density) { 4.dp.roundToPx() }
        assertEquals(FMTheme.colors.text, pixelAt(sampleX, outlineY))
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_ENTER)
        compose.runOnIdle { assertEquals(2, clicks) }
    }

    @Test
    fun longRussianLabelsWrapAtTwoHundredPercentFontScale() {
        val button = "Продолжить без авторизации и настроить семейный бюджет на этом устройстве"
        val description = "Проверяем состояние приложения и конфигурацию. Готовим первый экран."
        compose.setContent {
            val deviceDensity = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(deviceDensity, fontScale = 2f)) {
                FMTheme {
                    Surface(Modifier.widthIn(max = 320.dp)) {
                        Column(Modifier.padding(horizontal = 24.dp)) {
                            FMTextButton(button, {})
                            FMLoadingStatus("Загрузка…", description)
                        }
                    }
                }
            }
        }
        for (text in listOf(button, description)) {
            val layouts = mutableListOf<TextLayoutResult>()
            compose.onNodeWithText(text, useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { getLayout -> getLayout(layouts) }
            val layout = layouts.single()
            assertTrue(layout.lineCount > 1)
            assertFalse(layout.hasVisualOverflow)
        }
    }

    private fun pixelAt(
        x: Int,
        y: Int
    ) = compose.onRoot().captureToImage().toPixelMap()[x, y]
}
