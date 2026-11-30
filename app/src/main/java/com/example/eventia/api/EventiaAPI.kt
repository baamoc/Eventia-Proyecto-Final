package com.example.eventia.api

import com.example.eventia.api.models.AuthResponse
import com.example.eventia.api.models.CategoryDto
import com.example.eventia.api.models.EventDto
import com.example.eventia.api.models.LoginRequest
import com.example.eventia.api.models.RegisterRequest
import com.example.eventia.api.models.VenueDto
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface EventiaAPI {
    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    @GET("categories")
    suspend fun getCategories(): List<CategoryDto>

    // q y category son opcionales: si van null, Retrofit no los agrega a la URL
    @GET("events")
    suspend fun getEvents(
        @Query("q") query: String?,
        @Query("category") categoryId: Int?
    ): List<EventDto>

    @GET("events/{id}")
    suspend fun getEvent(@Path("id") id: Int): EventDto

    // Inscribirse y cancelar devuelven el evento actualizado (con los cupos nuevos)
    @POST("events/{id}/attendance")
    suspend fun attend(@Path("id") id: Int): EventDto

    @DELETE("events/{id}/attendance")
    suspend fun cancelAttendance(@Path("id") id: Int): EventDto

    @GET("me/attendances")
    suspend fun getMyAttendances(): List<EventDto>

    @GET("venues")
    suspend fun getVenues(): List<VenueDto>

    @GET("venues/{id}")
    suspend fun getVenue(@Path("id") id: Int): VenueDto

    @GET("venues/{id}/events")
    suspend fun getVenueEvents(@Path("id") id: Int): List<EventDto>
}
