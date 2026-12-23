package com.team5.movieguide.data.remote

import com.team5.movieguide.BuildConfig
import com.team5.movieguide.data.remote.api.KinopoiskApiService
import kotlinx.coroutines.CancellationException
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

/**
 * Сетевой модуль и безопасная обработка ошибок Kinopoisk API Unofficial.
 */
sealed interface NetworkResult<out T> {
    data class Success<T>(val data: T) : NetworkResult<T>
    data class Error(val message: String, val isOffline: Boolean = false) : NetworkResult<Nothing>
}

/**
 * Исключение при отсутствии KINOPOISK_API_KEY в local.properties.
 */
class MissingApiKeyException : IOException("Не указан API-ключ в local.properties")

object NetworkModule {

    private const val TIMEOUT_SECONDS = 15L
    private const val HEADER_API_KEY = "X-API-KEY"

    fun createApiService(): KinopoiskApiService {
        val apiKeyInterceptor = Interceptor { chain ->
            val apiKey = BuildConfig.KINOPOISK_API_KEY.trim()
            if (apiKey.isEmpty()) {
                throw MissingApiKeyException()
            }
            val request = chain.request().newBuilder()
                .addHeader(HEADER_API_KEY, apiKey)
                .addHeader("Accept", "application/json")
                .addHeader("Content-Type", "application/json")
                .build()
            chain.proceed(request)
        }

        val loggingInterceptor = HttpLoggingInterceptor().apply {
            redactHeader(HEADER_API_KEY)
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
            .retryOnConnectionFailure(true)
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
        } catch (e: CancellationException) {
            // Обязательно пробрасываем отмену корутины (нужно для flatMapLatest в поиске)
            throw e
        } catch (_: MissingApiKeyException) {
            NetworkResult.Error("Не указан API-ключ в local.properties", isOffline = false)
        } catch (_: SocketTimeoutException) {
            NetworkResult.Error("Превышено время ожидания сервера", isOffline = false)
        } catch (_: UnknownHostException) {
            NetworkResult.Error("Нет подключения к интернету", isOffline = true)
        } catch (_: IOException) {
            NetworkResult.Error("Нет подключения к интернету", isOffline = true)
        } catch (e: HttpException) {
            val msg = when (e.code()) {
                401 -> if (BuildConfig.KINOPOISK_API_KEY.isBlank()) {
                    "Не указан API-ключ в local.properties"
                } else {
                    "Неверный API-ключ Kinopoisk"
                }
                402, 429 -> "Превышен лимит запросов API"
                404 -> "Данные не найдены"
                in 500..599 -> "Ошибка сервера Kinopoisk (${e.code()})"
                else -> "Ошибка сервера (${e.code()})"
            }
            NetworkResult.Error(msg, isOffline = false)
        } catch (e: Exception) {
            NetworkResult.Error(e.localizedMessage ?: "Неизвестная ошибка", isOffline = false)
        }
    }
}
