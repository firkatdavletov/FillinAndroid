package com.firkat.fillin.feature.auth.data

import com.firkat.fillin.feature.auth.domain.AuthError
import com.firkat.fillin.feature.auth.domain.AuthFailure
import com.firkat.fillin.feature.auth.domain.PasswordResetRepository
import java.io.IOException
import java.net.HttpURLConnection.HTTP_BAD_REQUEST
import java.net.HttpURLConnection.HTTP_NO_CONTENT
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

internal interface PasswordResetApi {
    @POST("api/v4/auth/password-reset")
    suspend fun requestReset(
        @Body request: EmailAddressRequest
    ): Response<Unit>
}

internal class RetrofitPasswordResetRepository(private val api: PasswordResetApi?) : PasswordResetRepository {
    override suspend fun requestReset(
        email: String
    ) {
        val endpoint = api ?: throw AuthFailure(AuthError.NotConfigured)
        val response = try {
            endpoint.requestReset(EmailAddressRequest(email))
        } catch (_: IOException) {
            throw AuthFailure(AuthError.Network)
        }
        response.errorBody()?.close()
        when (response.code()) {
            HTTP_NO_CONTENT -> Unit
            HTTP_BAD_REQUEST -> throw AuthFailure(AuthError.InvalidEmail)
            HTTP_TOO_MANY_REQUESTS -> throw AuthFailure(AuthError.TooManyRequests)
            else -> throw AuthFailure(AuthError.SignInUnavailable)
        }
    }

    private companion object {
        const val HTTP_TOO_MANY_REQUESTS = 429
    }
}
