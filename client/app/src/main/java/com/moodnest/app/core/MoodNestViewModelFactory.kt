package com.moodnest.app.core

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.moodnest.app.ui.viewmodel.MoodNestViewModel

class MoodNestViewModelFactory(
    private val appContainer: AppContainer,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MoodNestViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MoodNestViewModel(
                authRepository = appContainer.authRepository,
                moodRepository = appContainer.moodRepository,
                preferenceRepository = appContainer.preferenceRepository,
                onSessionTokenChanged = appContainer::updateAccessToken,
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
