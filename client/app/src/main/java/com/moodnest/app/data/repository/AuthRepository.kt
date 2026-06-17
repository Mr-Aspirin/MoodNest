package com.moodnest.app.data.repository

import com.moodnest.app.data.remote.LoginRequestDto
import com.moodnest.app.data.remote.MoodNestApi
import com.moodnest.app.data.remote.RegisterRequestDto
import com.moodnest.app.data.remote.UpdateProfileRequestDto
import com.moodnest.app.model.AuthSession
import com.moodnest.app.model.AuthUser

class AuthRepository(
    private val api: MoodNestApi,
    private val preferenceRepository: PreferenceRepository,
) {
    suspend fun register(displayName: String, email: String, password: String): AuthSession {
        val response = api.register(
            RegisterRequestDto(
                email = email.trim(),
                password = password,
                displayName = displayName.trim(),
            ),
        )
        val user = response.user.toModel()
        preferenceRepository.saveSession(response.accessToken, user)
        return AuthSession(
            accessToken = response.accessToken,
            user = user,
        )
    }

    suspend fun login(email: String, password: String): AuthSession {
        val response = api.login(
            LoginRequestDto(
                email = email.trim(),
                password = password,
            ),
        )
        val user = response.user.toModel()
        preferenceRepository.saveSession(response.accessToken, user)
        return AuthSession(
            accessToken = response.accessToken,
            user = user,
        )
    }

    suspend fun updateProfile(
        displayName: String,
        currentPassword: String? = null,
        newPassword: String? = null,
    ): AuthUser {
        val response = api.updateProfile(
            UpdateProfileRequestDto(
                displayName = displayName.trim(),
                currentPassword = currentPassword?.takeIf { it.isNotBlank() },
                newPassword = newPassword?.takeIf { it.isNotBlank() },
            ),
        )
        val user = response.toModel()
        preferenceRepository.updateCurrentUser(user)
        return user
    }

    suspend fun logout() {
        preferenceRepository.clearSession()
    }
}

private fun com.moodnest.app.data.remote.AuthUserDto.toModel(): AuthUser {
    return AuthUser(
        id = id,
        email = email,
        displayName = displayName,
        createdAt = createdAt,
    )
}
