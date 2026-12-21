package com.madinasolution.core.network

import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

@Serializable
data class AuthUser(
    val id: String,
    val email: String,
    val name: String,
    val role: String,
    val phone: String? = null,
    val avatar: String? = null,
)

@Serializable
data class AuthApiError(
    val code: String,
    val message: String,
)

@Serializable
data class AuthApiResponse(
    val success: Boolean,
    val user: AuthUser? = null,
    val error: AuthApiError? = null,
)

@Serializable
data class LoginRequest(
    val email: String,
    val password: String,
)

@Serializable
data class RegisterRequest(
    val name: String,
    val email: String,
    val phone: String? = null,
    val password: String,
)

interface AuthApi {
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthApiResponse>

    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<AuthApiResponse>

    @GET("api/auth/me")
    suspend fun currentUser(): Response<AuthApiResponse>

    @POST("api/auth/logout")
    suspend fun logout(): Response<AuthApiResponse>
}
