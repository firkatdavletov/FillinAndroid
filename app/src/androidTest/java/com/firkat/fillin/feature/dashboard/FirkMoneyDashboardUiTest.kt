package com.firkat.fillin.feature.dashboard

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.firkat.fillin.feature.dashboard.ui.FirkMoneyDashboardScreen
import com.firkat.fillin.feature.dashboard.ui.dashboardRubles
import com.firkat.fillin.fmdesignsystem.FMTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FirkMoneyDashboardUiTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun compactDashboardShowsTheMockupDataInOneColumn() {
        show(widthDp = 390)

        val daily = compose.onNodeWithTag("dashboard-widget-daily-limit").getUnclippedBoundsInRoot()
        val balance = compose.onNodeWithTag("dashboard-widget-total-balance").getUnclippedBoundsInRoot()
        assertEquals(daily.left, balance.left)
        assertTrue(balance.top > daily.bottom)

        val labels = listOf(
            "5 декабря 2026", "Осталось на сегодня", dashboardRubles(1_650),
            dashboardRubles(2_400), dashboardRubles(750), dashboardRubles(86_450),
            "Ближайшие платежи", "Связь", dashboardRubles(900), "Коммунальные услуги", dashboardRubles(3_200),
            "Ожидаемый доход · 10 дек", "Зарплата", "+${dashboardRubles(32_000)}",
            "5–11 декабря · 7 дней", "Дефицит не ожидается", "105 тыс.", "85 тыс.", "65 тыс.",
            "05 дек", "08 дек", "11 дек", "По дневному лимиту", "Текущий темп"
        )
        labels.forEach { label ->
            compose.onNodeWithText(label).performScrollTo().assertIsDisplayed()
        }
        val summary = "Остаток на 11 декабря по дневному лимиту ${dashboardRubles(98_300)}, " +
            "при текущем темпе ${dashboardRubles(102_150)}"
        compose.onNodeWithContentDescription(summary).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun expandedDashboardAlignsTheFourCardsInTwoColumns() {
        show(widthDp = 840)
        val daily = compose.onNodeWithTag("dashboard-widget-daily-limit").getUnclippedBoundsInRoot()
        val balance = compose.onNodeWithTag("dashboard-widget-total-balance").getUnclippedBoundsInRoot()
        val payments = compose.onNodeWithTag("dashboard-widget-payments").getUnclippedBoundsInRoot()
        val forecast = compose.onNodeWithTag("dashboard-widget-balance-forecast").getUnclippedBoundsInRoot()

        assertEquals(daily.top, balance.top)
        assertEquals(payments.top, forecast.top)
        assertEquals(daily.left, payments.left)
        assertEquals(balance.left, forecast.left)
        assertTrue(balance.left > daily.right)
        assertTrue(payments.top > daily.bottom)
    }

    private fun show(
        widthDp: Int
    ) {
        compose.setContent {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
                CompositionLocalProvider(LocalDensity provides Density(widthPx / widthDp)) {
                    FMTheme(darkTheme = true) {
                        FirkMoneyDashboardScreen(Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}
