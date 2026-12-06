package com.inventtrack.di

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.inventtrack.InventTrackApplication
import com.inventtrack.data.export.ReportExporter
import com.inventtrack.ui.MainViewModel
import com.inventtrack.ui.analytics.AnalyticsViewModel
import com.inventtrack.ui.auth.LoginViewModel
import com.inventtrack.ui.auth.RegisterViewModel
import com.inventtrack.ui.categories.CategoryViewModel
import com.inventtrack.ui.chatbot.ChatViewModel
import com.inventtrack.ui.dashboard.DashboardViewModel
import com.inventtrack.ui.history.MovementHistoryViewModel
import com.inventtrack.ui.movements.MovementViewModel
import com.inventtrack.ui.products.ProductFormViewModel
import com.inventtrack.ui.products.ProductListViewModel
import com.inventtrack.ui.session.SessionViewModel
import com.inventtrack.ui.settings.SettingsViewModel
import com.inventtrack.ui.splash.SplashViewModel

/**
 * Fábrica única de ViewModels. Cada ViewModel recibe sus repositorios por constructor
 * desde el [AppContainer]; ningún ViewModel crea sus dependencias.
 *
 * Para agregar uno nuevo: `initializer { MiViewModel(inventTrackContainer().miRepository) }`
 * y en la pantalla `viewModel(factory = AppViewModelProvider.Factory)`.
 */
object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer {
            val container = inventTrackContainer()
            ProductListViewModel(
                container.productRepository,
                container.categoryRepository,
                container.movementRepository,
                container.loteRepository
            )
        }
        initializer {
            val container = inventTrackContainer()
            ProductFormViewModel(
                this.createSavedStateHandle(),
                container.productRepository,
                container.categoryRepository,
                container.loteRepository
            )
        }
        initializer { CategoryViewModel(inventTrackContainer().categoryRepository) }
        initializer {
            val container = inventTrackContainer()
            MovementViewModel(container.productRepository, container.movementRepository, container.loteRepository)
        }
        initializer {
            val container = inventTrackContainer()
            AnalyticsViewModel(
                container.movementRepository,
                container.productRepository,
                reportExporter = ReportExporter((this[APPLICATION_KEY] as InventTrackApplication))
            )
        }
        initializer { MainViewModel(inventTrackContainer().preferencesRepository) }
        initializer { SessionViewModel(inventTrackContainer().authRepository) }
        initializer {
            val container = inventTrackContainer()
            SplashViewModel(container.authRepository, container.productRepository)
        }
        initializer {
            val container = inventTrackContainer()
            SettingsViewModel(container.authRepository, container.preferencesRepository)
        }
        initializer {
            val container = inventTrackContainer()
            LoginViewModel(container.authRepository)
        }
        initializer {
            val container = inventTrackContainer()
            RegisterViewModel(container.authRepository)
        }
        initializer { MovementHistoryViewModel(inventTrackContainer().movementRepository) }
        initializer {
            val container = inventTrackContainer()
            DashboardViewModel(
                container.authRepository,
                container.productRepository,
                container.movementRepository
            )
        }
        initializer { ChatViewModel(inventTrackContainer().chatRepository) }
    }
}

fun CreationExtras.inventTrackContainer(): AppContainer =
    (this[APPLICATION_KEY] as InventTrackApplication).container
