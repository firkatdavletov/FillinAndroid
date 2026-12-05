package com.firkat.fillin.feature.auth.data

import com.firkat.fillin.feature.auth.domain.ServerUser
import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

@Serializable
data class ServerUserDto(
    val id: String,
    val firebaseUid: String,
    val displayName: String? = null,
    val email: String? = null
) {
    fun toDomain() = ServerUser(id, firebaseUid, displayName, email)
}

interface FirebaseAuthApi {
    @POST("api/v4/auth/firebase")
    suspend fun authenticate(
        @Header("Authorization") authorization: String
    ): Response<ServerUserDto>
}

@Serializable
internal data class EmailAddressRequest(val email: String)

@Serializable
internal data class EmailLookupResponse(val exists: Boolean)

internal interface EmailLookupApi {
    @POST("api/v4/auth/email-exists")
    suspend fun emailExists(
        @Body request: EmailAddressRequest
    ): Response<EmailLookupResponse>
}
