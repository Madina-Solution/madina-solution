package com.madinasolution.android.account

import com.madinasolution.core.network.AuthApi
import com.madinasolution.core.network.AuthApiResponse
import com.madinasolution.core.network.AuthUser
import com.madinasolution.core.network.LoginRequest
import com.madinasolution.core.network.RegisterRequest
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import javax.inject.Inject

class AuthRepository @Inject constructor(
    private val api: AuthApi,
    private val json: Json,
) {
    suspend fun currentUser(): AuthUser? {
        val response = api.currentUser()
        if (!response.isSuccessful) throw AuthException(errorMessage(response.errorBody()?.string()))
        return response.body()?.user
    }

    suspend fun login(email: String, password: String): AuthUser {
        val response = api.login(LoginRequest(email.trim(), password))
        if (!response.isSuccessful) throw AuthException(errorMessage(response.errorBody()?.string()))
        return response.body()?.user ?: throw AuthException("Server tidak mengembalikan data akun.")
    }

    suspend fun register(name: String, email: String, phone: String, password: String): AuthUser {
        val response = api.register(
            RegisterRequest(
                name = name.trim(),
                email = email.trim(),
                phone = phone.trim().ifBlank { null },
                password = password,
            ),
        )
        if (!response.isSuccessful) throw AuthException(errorMessage(response.errorBody()?.string()))
        return response.body()?.user ?: throw AuthException("Server tidak mengembalikan data akun.")
    }

    suspend fun logout() {
        val response = api.logout()
        if (!response.isSuccessful) throw AuthException(errorMessage(response.errorBody()?.string()))
    }

    private fun errorMessage(payload: String?): String {
        if (payload.isNullOrBlank()) return "Permintaan tidak dapat diproses. Silakan coba lagi."
        val apiMessage = runCatching {
            json.decodeFromString<AuthApiResponse>(payload).error?.message
        }.getOrNull()
        return apiMessage?.takeIf(String::isNotBlank)
            ?: "Permintaan tidak dapat diproses. Silakan coba lagi."
    }
}

class AuthException(message: String) : Exception(message)
