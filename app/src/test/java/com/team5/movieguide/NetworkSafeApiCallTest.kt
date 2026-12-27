package com.team5.movieguide

import com.team5.movieguide.data.remote.MissingApiKeyException
import com.team5.movieguide.data.remote.NetworkModule
import com.team5.movieguide.data.remote.NetworkResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class NetworkSafeApiCallTest {

    @Test
    fun `safeApiCall returns Success when block succeeds`() = runTest {
        val result = NetworkModule.safeApiCall { "ok" }
        assertTrue(result is NetworkResult.Success)
        assertEquals("ok", (result as NetworkResult.Success).data)
    }

    @Test
    fun `safeApiCall maps offline, timeout and missing key errors accurately`() = runTest {
        val offline = NetworkModule.safeApiCall<Unit> { throw UnknownHostException("offline") }
        assertTrue(offline is NetworkResult.Error && offline.isOffline)

        val ioError = NetworkModule.safeApiCall<Unit> { throw IOException("reset") }
        assertTrue(ioError is NetworkResult.Error && ioError.isOffline)

        val timeout = NetworkModule.safeApiCall<Unit> { throw SocketTimeoutException("timeout") }
        assertTrue(timeout is NetworkResult.Error && !timeout.isOffline)

        val missingKey = NetworkModule.safeApiCall<Unit> { throw MissingApiKeyException() }
        assertTrue(missingKey is NetworkResult.Error)
        assertFalse((missingKey as NetworkResult.Error).isOffline)
    }

    @Test
    fun `safeApiCall maps HTTP status codes without crashing`() = runTest {
        fun httpError(code: Int): HttpException {
            val body = "{}".toResponseBody("application/json".toMediaType())
            return HttpException(Response.error<String>(code, body))
        }

        val r404 = NetworkModule.safeApiCall<Unit> { throw httpError(404) } as NetworkResult.Error
        assertEquals("Данные не найдены", r404.message)

        val r429 = NetworkModule.safeApiCall<Unit> { throw httpError(429) } as NetworkResult.Error
        assertEquals("Превышен лимит запросов API", r429.message)

        val r504 = NetworkModule.safeApiCall<Unit> { throw httpError(504) } as NetworkResult.Error
        assertTrue(r504.message.contains("504"))
    }

    @Test(expected = CancellationException::class)
    fun `safeApiCall rethrows CancellationException to preserve coroutine cancellation`() = runTest {
        NetworkModule.safeApiCall<Unit> { throw CancellationException("cancelled") }
    }
}
