package com.firkat.fillin.feature.settings.di

import com.firkat.fillin.feature.settings.ui.SettingsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

internal val settingsModule = module {
    viewModel { SettingsViewModel() }
}
