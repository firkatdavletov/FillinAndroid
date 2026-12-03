package com.firkat.fillin.feature.launch.di

import com.firkat.fillin.feature.launch.presentation.LaunchViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val launchModule = module {
    viewModel { LaunchViewModel(get(), get(), get()) }
}
