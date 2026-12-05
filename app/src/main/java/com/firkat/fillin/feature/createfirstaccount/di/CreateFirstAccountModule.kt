package com.firkat.fillin.feature.createfirstaccount.di

import com.firkat.fillin.feature.createfirstaccount.ui.CreateFirstAccountViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

internal val createFirstAccountModule = module {
    viewModel { CreateFirstAccountViewModel(get()) }
}
