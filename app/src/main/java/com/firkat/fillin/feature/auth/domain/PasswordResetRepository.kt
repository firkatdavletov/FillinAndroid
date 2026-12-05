package com.firkat.fillin.feature.auth.domain

internal fun interface PasswordResetRepository {
    suspend fun requestReset(
        email: String
    )
}
