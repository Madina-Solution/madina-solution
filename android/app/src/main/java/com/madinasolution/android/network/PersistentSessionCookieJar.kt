package com.madinasolution.android.network

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Persists only Madina's HttpOnly session cookie. The encrypted blob is stored
 * in private app preferences; the AES key is generated and retained by Android
 * Keystore and is not exportable from the device.
 */
class PersistentSessionCookieJar(
    context: Context,
    private val apiBaseUrl: HttpUrl,
) : CookieJar {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    private val lock = Any()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (!isAllowedOrigin(url)) return

        synchronized(lock) {
            val stored = readCookies().toMutableList()

            cookies
                .filter { cookie ->
                    cookie.name == SESSION_COOKIE &&
                        cookie.secure &&
                        cookie.matches(apiBaseUrl)
                }
                .forEach { cookie ->
                    stored.removeAll { it.name == cookie.name && it.domain == cookie.domain }
                    if (cookie.expiresAt > System.currentTimeMillis()) {
                        stored.add(cookie.toStoredCookie())
                    }
                }

            writeCookies(stored)
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        if (!isAllowedOrigin(url)) return emptyList()

        synchronized(lock) {
            val now = System.currentTimeMillis()
            val stored = readCookies()
            val valid = stored.filter { it.expiresAt > now }
            if (valid.size != stored.size) writeCookies(valid)

            return valid.mapNotNull { it.toCookie() }
                .filter { it.matches(url) }
        }
    }

    fun clear() {
        synchronized(lock) {
            preferences.edit().remove(COOKIE_BLOB_KEY).commit()
        }
    }

    private fun isAllowedOrigin(url: HttpUrl): Boolean =
        url.isHttps && url.host == apiBaseUrl.host && url.port == apiBaseUrl.port

    private fun readCookies(): List<StoredCookie> {
        val encoded = preferences.getString(COOKIE_BLOB_KEY, null) ?: return emptyList()
        return try {
            val encrypted = Base64.decode(encoded, Base64.NO_WRAP)
            require(encrypted.size > GCM_IV_LENGTH) { "Encrypted cookie payload is truncated" }

            val iv = encrypted.copyOfRange(0, GCM_IV_LENGTH)
            val ciphertext = encrypted.copyOfRange(GCM_IV_LENGTH, encrypted.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            val plaintext = cipher.doFinal(ciphertext)
            json.decodeFromString<List<StoredCookie>>(plaintext.toString(Charsets.UTF_8))
                .filter { it.name == SESSION_COOKIE && it.secure && it.expiresAt > System.currentTimeMillis() }
        } catch (_: Exception) {
            // Keystore key invalidation, app restore or corrupted data must
            // fail closed: remove the unusable session and ask the user to log in.
            preferences.edit().remove(COOKIE_BLOB_KEY).commit()
            emptyList()
        }
    }

    private fun writeCookies(cookies: List<StoredCookie>) {
        if (cookies.isEmpty()) {
            preferences.edit().remove(COOKIE_BLOB_KEY).commit()
            return
        }

        try {
            val plaintext = json.encodeToString(cookies)
                .toByteArray(Charsets.UTF_8)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val ciphertext = cipher.doFinal(plaintext)
            val payload = cipher.iv + ciphertext
            val encoded = Base64.encodeToString(payload, Base64.NO_WRAP)
            check(preferences.edit().putString(COOKIE_BLOB_KEY, encoded).commit()) {
                "Unable to persist session cookie"
            }
        } catch (error: Exception) {
            clear()
            throw IllegalStateException("Unable to encrypt the Madina session cookie", error)
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) {
            val usable = runCatching {
                Cipher.getInstance(TRANSFORMATION).apply {
                    init(Cipher.ENCRYPT_MODE, existing)
                }
            }.isSuccess
            if (usable) return existing

            // Keystore keys can be invalidated after device security changes.
            // Remove the unusable alias so a fresh session key can be generated.
            keyStore.deleteEntry(KEY_ALIAS)
        }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build(),
        )
        return generator.generateKey()
    }

    private fun Cookie.toStoredCookie() = StoredCookie(
        name = name,
        value = value,
        domain = domain,
        path = path,
        expiresAt = expiresAt,
        hostOnly = hostOnly,
        secure = secure,
        httpOnly = httpOnly,
    )

    private fun StoredCookie.toCookie(): Cookie? = runCatching {
        val builder = Cookie.Builder()
            .name(name)
            .value(value)
            .path(path)
            .expiresAt(expiresAt)

        if (hostOnly) builder.hostOnlyDomain(domain) else builder.domain(domain)
        if (secure) builder.secure()
        if (httpOnly) builder.httpOnly()
        builder.build()
    }.getOrNull()

    @Serializable
    private data class StoredCookie(
        val name: String,
        val value: String,
        val domain: String,
        val path: String,
        val expiresAt: Long,
        val hostOnly: Boolean,
        val secure: Boolean,
        val httpOnly: Boolean,
    )

    private companion object {
        const val SESSION_COOKIE = "madina_session"
        const val PREFERENCES_NAME = "madina_secure_session"
        const val COOKIE_BLOB_KEY = "encrypted_cookie_blob"
        const val KEY_ALIAS = "madina_solution_session_cookie_key"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_IV_LENGTH = 12
        const val GCM_TAG_BITS = 128
        val json = Json { ignoreUnknownKeys = true }
    }
}
