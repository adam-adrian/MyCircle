package id.halaqohku.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import id.halaqohku.app.data.AppPreferences
import id.halaqohku.app.data.HalaqohRepository
import id.halaqohku.app.ui.viewmodel.ExportViewModel
import id.halaqohku.app.ui.viewmodel.HalaqohViewModel
import id.halaqohku.app.ui.viewmodel.SantriViewModel
import id.halaqohku.app.ui.viewmodel.StatistikViewModel

class AppViewModelFactory(
    private val repository: HalaqohRepository,
    private val preferences: AppPreferences
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        val savedStateHandle = extras.createSavedStateHandle()
        return when {
            modelClass.isAssignableFrom(HalaqohViewModel::class.java) ->
                HalaqohViewModel(repository, preferences, savedStateHandle) as T
            modelClass.isAssignableFrom(SantriViewModel::class.java) ->
                SantriViewModel(repository) as T
            modelClass.isAssignableFrom(ExportViewModel::class.java) ->
                ExportViewModel(repository, preferences, savedStateHandle) as T
            modelClass.isAssignableFrom(StatistikViewModel::class.java) ->
                StatistikViewModel(repository, savedStateHandle) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
