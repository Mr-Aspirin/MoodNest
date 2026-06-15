package com.moodnest.app.core

import android.content.Context
import com.moodnest.app.data.local.AppDatabase
import com.moodnest.app.data.remote.ApiClient
import com.moodnest.app.data.repository.AuthRepository
import com.moodnest.app.data.repository.MoodRepository
import com.moodnest.app.data.repository.PreferenceRepository

class AppContainer(context: Context) {
    private val database = AppDatabase.build(context)
    @Volatile
    private var cachedAccessToken: String? = null
    val preferenceRepository = PreferenceRepository(context)
    private val api = ApiClient.createApi { cachedAccessToken }

    val moodRepository = MoodRepository(
        api = api,
        dao = database.moodEntryDao(),
    )
    val authRepository = AuthRepository(
        api = api,
        preferenceRepository = preferenceRepository,
    )

    fun updateAccessToken(token: String?) {
        cachedAccessToken = token
    }
}
