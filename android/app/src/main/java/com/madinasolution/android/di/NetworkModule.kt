package com.madinasolution.android.di

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import android.content.Context
import com.madinasolution.android.BuildConfig
import com.madinasolution.android.network.PersistentSessionCookieJar
import com.madinasolution.android.cart.EncryptedCartStore
import com.madinasolution.core.network.AuthApi
import com.madinasolution.core.network.CatalogApi
import com.madinasolution.core.network.CheckoutApi
import com.madinasolution.core.network.OrdersApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.CookieJar
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides @Singleton
    fun json(): Json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    @Provides @Singleton
    fun persistentSessionCookieJar(@ApplicationContext context: Context): PersistentSessionCookieJar =
        PersistentSessionCookieJar(context, BuildConfig.API_BASE_URL.toHttpUrl())

    @Provides @Singleton
    fun encryptedCartStore(@ApplicationContext context: Context): EncryptedCartStore =
        EncryptedCartStore(context)

    @Provides @Singleton
    fun sessionCookieJar(cookieJar: PersistentSessionCookieJar): CookieJar = cookieJar

    @Provides @Singleton
    fun httpClient(cookieJar: CookieJar): OkHttpClient = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(25, TimeUnit.SECONDS)
        .build()

    @Provides @Singleton
    fun authApi(client: OkHttpClient, json: Json): AuthApi = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL.trimEnd('/') + "/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(AuthApi::class.java)

    @Provides @Singleton
    fun catalogApi(client: OkHttpClient, json: Json): CatalogApi = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL.trimEnd('/') + "/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(CatalogApi::class.java)

    @Provides @Singleton
    fun checkoutApi(client: OkHttpClient, json: Json): CheckoutApi = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL.trimEnd('/') + "/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(CheckoutApi::class.java)

    @Provides @Singleton
    fun ordersApi(client: OkHttpClient, json: Json): OrdersApi = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL.trimEnd('/') + "/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(OrdersApi::class.java)
}
