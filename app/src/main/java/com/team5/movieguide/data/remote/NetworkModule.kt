package com.team5.movieguide.data.remote

import com.team5.movieguide.BuildConfig
import com.team5.movieguide.data.remote.api.KinopoiskApiService
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

/**
 * Сетевой модуль и безопасная обработка ошибок API.
 * TODO (Участник 2 - Network): проверить коды ошибок Kinopoisk API (401, 402, 429, 500)
 * и убедиться, что таймауты и X-API-KEY работают корректно.
 */
sealed interface NetworkResult<out T> {
    data class Success<T>(val data: T) : NetworkResult<T>
    data class Error(val message: String, val isOffline: Boolean = false) : NetworkResult<Nothing>
}

object NetworkModule {

    private const val TIMEOUT_SECONDS = 15L

    fun createApiService(): KinopoiskApiService {
        val apiKeyInterceptor = Interceptor { chain ->
            val request = chain.request().newBuilder()
                .addHeader("X-API-KEY", BuildConfig.KINOPOISK_API_KEY)
                .addHeader("Content-Type", "application/json")
                .build()
            chain.proceed(request)
        }

        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(apiKeyInterceptor)
            .addInterceptor(loggingInterceptor)
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(BuildConfig.KINOPOISK_BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(KinopoiskApiService::class.java)
    }

    suspend fun <T> safeApiCall(block: suspend () -> T): NetworkResult<T> {
        return try {
            NetworkResult.Success(block())
        } catch (e: SocketTimeoutException) {
            NetworkResult.Error("Превышено время ожидания сервера", isOffline = false)
        } catch (e: IOException) {
            NetworkResult.Error("Нет подключения к интернету", isOffline = true)
        } catch (e: HttpException) {
            val msg = when (e.code()) {
                401 -> "Неверный API-ключ Kinopoisk"
                402, 429 -> "Превышен лимит запросов API"
                404 -> "Данные не найдены"
                else -> "Ошибка сервера (${e.code()})"
            }
            NetworkResult.Error(msg, isOffline = false)
        } catch (e: Exception) {
            NetworkResult.Error(e.localizedMessage ?: "Неизвестная ошибка")
        }
    }
}
