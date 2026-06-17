package com.moodnest.app.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface MoodNestApi {
    @GET("health")
    suspend fun healthCheck(): Map<String, String>

    @POST("api/auth/register")
    suspend fun register(@Body body: RegisterRequestDto): AuthResponseDto

    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequestDto): AuthResponseDto

    @GET("api/auth/me")
    suspend fun getProfile(): AuthUserDto

    @PUT("api/auth/me")
    suspend fun updateProfile(@Body body: UpdateProfileRequestDto): AuthUserDto

    @GET("api/entries")
    suspend fun getEntries(
        @Query("date") date: String? = null,
        @Query("limit") limit: Int = 30,
    ): MoodEntryListDto

    @POST("api/entries")
    suspend fun createEntry(@Body body: MoodEntryRequestDto): MoodEntryDto

    @DELETE("api/entries/{entryId}")
    suspend fun deleteEntry(@Path("entryId") entryId: Int)

    @GET("api/entries/trends")
    suspend fun getTrends(@Query("days") days: Int): TrendSummaryDto

    @GET("api/reminders")
    suspend fun getReminder(): ReminderResponseDto

    @PUT("api/reminders")
    suspend fun updateReminder(@Body body: ReminderRequestDto): ReminderResponseDto
}
