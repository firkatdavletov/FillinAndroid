package com.firkat.fillin.feature.auth.domain

internal fun interface EmailLookupRepository {
    suspend fun exists(email: String): Boolean
}

private val emailPattern = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

internal fun isValidEmail(email: String): Boolean = emailPattern.matches(email)
