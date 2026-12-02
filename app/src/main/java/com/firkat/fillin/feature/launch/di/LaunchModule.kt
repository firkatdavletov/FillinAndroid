package com.firkat.fillin.feature.launch.di

import com.firkat.fillin.feature.launch.data.RoomLocalBudgetRestorer
import com.firkat.fillin.feature.launch.domain.LocalBudgetRestorer
import com.firkat.fillin.feature.launch.presentation.LaunchViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val launchModule = module {
    single<LocalBudgetRestorer> { RoomLocalBudgetRestorer(get(), get(), get()) }
    viewModel { LaunchViewModel(get(), get(), get(), get()) }
}
