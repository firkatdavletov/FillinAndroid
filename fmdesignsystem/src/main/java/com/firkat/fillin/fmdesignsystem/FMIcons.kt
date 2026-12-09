package com.firkat.fillin.fmdesignsystem

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource

object FMIcons {
    val Home: Painter @Composable get() = painterResource(R.drawable.fm_ic_home)
    val HomeSelected: Painter @Composable get() = painterResource(R.drawable.fm_ic_home_selected)
    val Wallet: Painter @Composable get() = painterResource(R.drawable.fm_ic_wallet)
    val Operations: Painter @Composable get() = painterResource(R.drawable.fm_ic_operations)
    val Plans: Painter @Composable get() = painterResource(R.drawable.fm_ic_plans)
    val Analytics: Painter @Composable get() = painterResource(R.drawable.fm_ic_analytics)
    val Forecast: Painter @Composable get() = painterResource(R.drawable.fm_ic_forecast)
    val History: Painter @Composable get() = painterResource(R.drawable.fm_ic_history)
    val Add: Painter @Composable get() = painterResource(R.drawable.fm_ic_add)
    val ArrowForward: Painter @Composable get() = painterResource(R.drawable.fm_ic_arrow_forward)
    val ArrowOutward: Painter @Composable get() = painterResource(R.drawable.fm_ic_arrow_outward)
    val Check: Painter @Composable get() = painterResource(R.drawable.fm_ic_check)
    val Income: Painter @Composable get() = painterResource(R.drawable.fm_ic_income)
    val Expense: Painter @Composable get() = painterResource(R.drawable.fm_ic_expense)
    val Categories: Painter @Composable get() = painterResource(R.drawable.fm_ic_categories)
    val Profile: Painter @Composable get() = painterResource(R.drawable.fm_ic_profile)
    val Settings: Painter @Composable get() = painterResource(R.drawable.fm_ic_settings)
    val ChevronRight: Painter @Composable get() = painterResource(R.drawable.fm_ic_chevron_right)
    val Repeat: Painter @Composable get() = painterResource(R.drawable.fm_ic_repeat)
    val DailyLimit: Painter @Composable get() = painterResource(R.drawable.fm_ic_daily_limit)
    val Transfer: Painter @Composable get() = painterResource(R.drawable.fm_ic_transfer)
    val Info: Painter @Composable get() = painterResource(R.drawable.fm_ic_info)
    val Error: Painter @Composable get() = painterResource(R.drawable.fm_ic_error)
    val Success: Painter @Composable get() = painterResource(R.drawable.fm_ic_success)
}
