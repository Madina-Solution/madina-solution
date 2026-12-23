package com.madinasolution.android.account

import com.madinasolution.core.network.AuthApi
import com.madinasolution.core.network.AuthApiResponse
import com.madinasolution.core.network.AuthUser
import com.madinasolution.core.network.LoginRequest
import com.madinasolution.core.network.RegisterRequest
import com.madinasolution.android.network.PersistentSessionCookieJar
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import javax.inject.Inject

class AuthRepository @Inject constructor(
    private val api: AuthApi,
    private val json: Json,
    private val sessionCookieJar: PersistentSessionCookieJar,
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
        try {
            val response = api.logout()
            if (!response.isSuccessful) {
                throw AuthException(errorMessage(response.errorBody()?.string()))
            }
        } finally {
            // A local logout must clear the device's only persisted session
            // credential even when the request fails or Set-Cookie is absent.
            sessionCookieJar.clear()
        }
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
