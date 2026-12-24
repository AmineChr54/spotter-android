package com.amine.anvil.ui.common

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.amine.anvil.AnvilApp

/** Reaches the hand-rolled dependency container from a ViewModel initializer. */
val CreationExtras.app: AnvilApp
    get() = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as AnvilApp

inline fun <reified VM : androidx.lifecycle.ViewModel> anvilFactory(
    crossinline create: (AnvilApp) -> VM,
) = viewModelFactory { initializer { create(app) } }
