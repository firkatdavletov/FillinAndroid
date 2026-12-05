package com.firkat.fillin.feature.auth.data

import com.firkat.fillin.feature.auth.domain.EmailLookupRepository
import com.firkat.fillin.feature.auth.domain.ServerAuthError
import com.firkat.fillin.feature.auth.domain.ServerAuthFailure
import java.io.IOException
import java.net.HttpURLConnection.HTTP_NOT_FOUND
import kotlinx.serialization.SerializationException

internal class RetrofitEmailLookupRepository(private val api: EmailLookupApi?) : EmailLookupRepository {
    override suspend fun exists(
        email: String
    ): Boolean {
        val endpoint = api ?: throw ServerAuthFailure(ServerAuthError.NotConfigured)
        try {
            val response = endpoint.emailExists(EmailAddressRequest(email))
            response.errorBody()?.close()
            if (response.code() == HTTP_NOT_FOUND) throw ServerAuthFailure(ServerAuthError.NotFound)
            return response.body()?.exists ?: throw ServerAuthFailure(ServerAuthError.Unavailable)
        } catch (_: IOException) {
            throw ServerAuthFailure(ServerAuthError.Network)
        } catch (_: SerializationException) {
            throw ServerAuthFailure(ServerAuthError.Unavailable)
        }
    }
}
