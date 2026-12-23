package com.madinasolution.android.cart

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import com.madinasolution.core.network.CreateOrderRequest
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

@Serializable
data class CartItemDraft(
    val lineId: String,
    val productId: String? = null,
    val serviceId: String? = null,
    val kind: String,
    val name: String,
    val slug: String,
    val imageUrl: String? = null,
    val unit: String,
    val minOrder: Int = 1,
    val quantity: Int,
    val selectedOptions: Map<String, String> = emptyMap(),
    val notes: String = "",
)

class EncryptedCartStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    @Synchronized
    fun load(): List<CartItemDraft> {
        val encoded = preferences.getString(CART_BLOB_KEY, null) ?: return emptyList()
        return try {
            val encrypted = Base64.decode(encoded, Base64.NO_WRAP)
            require(encrypted.size > GCM_IV_LENGTH)
            val iv = encrypted.copyOfRange(0, GCM_IV_LENGTH)
            val ciphertext = encrypted.copyOfRange(GCM_IV_LENGTH, encrypted.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            val plaintext = cipher.doFinal(ciphertext).toString(Charsets.UTF_8)
            json.decodeFromString<List<CartItemDraft>>(plaintext)
                .filter { it.quantity in 1..MAX_QUANTITY }
                .take(MAX_LINES)
        } catch (_: Exception) {
            // A restored/corrupt blob or invalidated Keystore key must fail
            // closed. Do not recover by writing cart details as plaintext.
            preferences.edit().remove(CART_BLOB_KEY).commit()
            emptyList()
        }
    }

    @Synchronized
    fun save(items: List<CartItemDraft>) {
        val safeItems = items
            .filter { it.quantity in 1..MAX_QUANTITY }
            .take(MAX_LINES)
        if (safeItems.isEmpty()) {
            preferences.edit().remove(CART_BLOB_KEY).commit()
            return
        }

        val plaintext = json.encodeToString(safeItems).toByteArray(Charsets.UTF_8)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.iv + cipher.doFinal(plaintext)
        val encoded = Base64.encodeToString(encrypted, Base64.NO_WRAP)
        check(preferences.edit().putString(CART_BLOB_KEY, encoded).commit()) {
            "Unable to persist encrypted cart"
        }
    }

    @Synchronized
    fun clear() {
        preferences.edit().remove(CART_BLOB_KEY).commit()
    }

    @Synchronized
    fun loadOrderKey(): String? {
        val encoded = preferences.getString(ORDER_KEY_BLOB_KEY, null) ?: return null
        return runCatching {
            val encrypted = Base64.decode(encoded, Base64.NO_WRAP)
            require(encrypted.size > GCM_IV_LENGTH)
            val iv = encrypted.copyOfRange(0, GCM_IV_LENGTH)
            val ciphertext = encrypted.copyOfRange(GCM_IV_LENGTH, encrypted.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            val value = cipher.doFinal(ciphertext).toString(Charsets.UTF_8)
            java.util.UUID.fromString(value)
            value
        }.getOrElse {
            preferences.edit().remove(ORDER_KEY_BLOB_KEY).commit()
            null
        }
    }

    @Synchronized
    fun saveOrderKey(value: String) {
        java.util.UUID.fromString(value)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.iv + cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val encoded = Base64.encodeToString(encrypted, Base64.NO_WRAP)
        check(preferences.edit().putString(ORDER_KEY_BLOB_KEY, encoded).commit()) {
            "Unable to persist encrypted order idempotency key"
        }
    }

    @Synchronized
    fun loadOrderRequest(): CreateOrderRequest? {
        val encoded = preferences.getString(ORDER_REQUEST_BLOB_KEY, null) ?: return null
        return runCatching {
            val encrypted = Base64.decode(encoded, Base64.NO_WRAP)
            require(encrypted.size > GCM_IV_LENGTH)
            val iv = encrypted.copyOfRange(0, GCM_IV_LENGTH)
            val ciphertext = encrypted.copyOfRange(GCM_IV_LENGTH, encrypted.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            val plaintext = cipher.doFinal(ciphertext).toString(Charsets.UTF_8)
            json.decodeFromString<CreateOrderRequest>(plaintext)
        }.getOrElse {
            preferences.edit()
                .remove(ORDER_REQUEST_BLOB_KEY)
                .remove(ORDER_KEY_BLOB_KEY)
                .commit()
            null
        }
    }

    @Synchronized
    fun saveOrderRequest(value: CreateOrderRequest) {
        val plaintext = json.encodeToString(value).toByteArray(Charsets.UTF_8)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.iv + cipher.doFinal(plaintext)
        val encoded = Base64.encodeToString(encrypted, Base64.NO_WRAP)
        check(preferences.edit().putString(ORDER_REQUEST_BLOB_KEY, encoded).commit()) {
            "Unable to persist encrypted checkout request"
        }
    }

    @Synchronized
    fun clearOrderKey() {
        preferences.edit()
            .remove(ORDER_KEY_BLOB_KEY)
            .remove(ORDER_REQUEST_BLOB_KEY)
            .commit()
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) {
            val usable = runCatching {
                Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, existing) }
            }.isSuccess
            if (usable) return existing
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

    private companion object {
        const val PREFERENCES_NAME = "madina_secure_cart"
        const val CART_BLOB_KEY = "encrypted_cart_blob"
        const val ORDER_KEY_BLOB_KEY = "encrypted_order_key_blob"
        const val ORDER_REQUEST_BLOB_KEY = "encrypted_order_request_blob"
        const val KEY_ALIAS = "madina_solution_cart_key"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_IV_LENGTH = 12
        const val GCM_TAG_BITS = 128
        const val MAX_LINES = 50
        const val MAX_QUANTITY = 1_000_000
        val json = Json { ignoreUnknownKeys = true }
    }
}
