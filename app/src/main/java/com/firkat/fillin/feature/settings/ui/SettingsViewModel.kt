package com.firkat.fillin.feature.settings.ui

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import com.firkat.fillin.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal data class SettingsUiState(
    @param:StringRes val budgetNameRes: Int = R.string.budget_overview_title
)

internal class SettingsViewModel : ViewModel() {
    val uiState = MutableStateFlow(SettingsUiState()).asStateFlow()
}
