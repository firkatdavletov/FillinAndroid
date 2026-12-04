package com.firkat.fillin.feature.auth.data

import com.firkat.fillin.feature.auth.domain.ServerAuthError
import com.firkat.fillin.feature.auth.domain.ServerAuthFailure
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class EmailLookupRepositoryTest {
    @Test fun `lookup uses the unauthenticated JSON endpoint`() = runBlocking {
        assertTrue(repository(200, """{"exists":true}""").exists(EMAIL))
        assertFalse(repository(200, """{"exists":false}""").exists(EMAIL))
    }

    @Test fun `lookup reports HTTP 404 separately`() = runBlocking {
        val failure = runCatching { repository(404, "{}").exists(EMAIL) }.exceptionOrNull()
        assertEquals(ServerAuthError.NotFound, (failure as ServerAuthFailure).reason)
    }

    @Test fun `outages and incomplete replies cannot be mistaken for a missing account`() = runBlocking {
        for ((code, json) in listOf(503 to """{"exists":false}""", 200 to "{}")) {
            val failure = runCatching { repository(code, json).exists(EMAIL) }.exceptionOrNull()
            assertEquals(ServerAuthError.Unavailable, (failure as ServerAuthFailure).reason)
        }
    }

    private fun repository(
        statusCode: Int,
        json: String
    ): RetrofitEmailLookupRepository {
        val mediaType = "application/json".toMediaType()
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            assertEquals("POST", request.method)
            assertEquals("/api/v4/auth/email-exists", request.url.encodedPath)
            assertNull(request.header("Authorization"))
            val body = Buffer()
            requireNotNull(request.body).writeTo(body)
            assertEquals("""{"email":"$EMAIL"}""", body.readUtf8())
            Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(statusCode)
                .message("Synthetic response")
                .body(json.toResponseBody(mediaType))
                .build()
        }.build()
        val api = Retrofit.Builder()
            .baseUrl("https://example.test/")
            .client(client)
            .addConverterFactory(Json.asConverterFactory(mediaType))
            .build().create(EmailLookupApi::class.java)
        return RetrofitEmailLookupRepository(api)
    }

    private companion object {
        const val EMAIL = "user@example.test"
    }
}
