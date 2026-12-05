package com.firkat.fillin.feature.auth.data

import com.firkat.fillin.feature.auth.domain.AuthError
import com.firkat.fillin.feature.auth.domain.AuthFailure
import java.io.IOException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class PasswordResetRepositoryTest {
    @Test fun requestPostsOnlyEmailWithoutAuthenticationAndAccepts204() = runBlocking {
        repository(204).requestReset(EMAIL)
    }

    @Test fun rejectedAndUnavailableRequestsReportTheRelevantError() = runBlocking {
        val errors = mapOf(
            400 to AuthError.InvalidEmail,
            429 to AuthError.TooManyRequests,
            503 to AuthError.SignInUnavailable,
            200 to AuthError.SignInUnavailable,
            null to AuthError.Network
        )
        for ((status, expected) in errors) {
            val failure = runCatching { repository(status).requestReset(EMAIL) }.exceptionOrNull()
            assertEquals(expected, (failure as AuthFailure).error)
        }
    }

    private fun repository(
        status: Int?
    ): RetrofitPasswordResetRepository {
        val mediaType = "application/json".toMediaType()
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            assertEquals("POST", request.method)
            assertEquals("/api/v4/auth/password-reset", request.url.encodedPath)
            assertNull(request.header("Authorization"))
            val body = Buffer()
            requireNotNull(request.body).writeTo(body)
            assertEquals("""{"email":"$EMAIL"}""", body.readUtf8())
            if (status == null) throw IOException("Synthetic network failure")
            Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(status)
                .message("Synthetic response")
                .body("".toResponseBody(mediaType))
                .build()
        }.build()
        val api = Retrofit.Builder()
            .baseUrl("https://example.test/")
            .client(client)
            .addConverterFactory(Json.asConverterFactory(mediaType))
            .build()
            .create(PasswordResetApi::class.java)
        return RetrofitPasswordResetRepository(api)
    }

    private companion object {
        const val EMAIL = "user@example.test"
    }
}
