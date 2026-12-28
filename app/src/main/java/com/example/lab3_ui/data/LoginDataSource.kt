package com.example.lab3_ui.data

import com.example.lab3_ui.data.model.LoggedInUser
import java.io.IOException

/**
 * Class that handles authentication w/ login credentials and retrieves user information.
 */
class LoginDataSource {

    fun login(username: String, password: String): Result<LoggedInUser> {
        return try {
            val trimmed = username.trim()
            val displayName = if (trimmed.contains("@")) {
                trimmed.substringBefore("@").ifBlank { trimmed }
            } else {
                trimmed
            }
            val user = LoggedInUser(java.util.UUID.randomUUID().toString(), displayName)
            Result.Success(user)
        } catch (e: Throwable) {
            Result.Error(IOException("Error logging in", e))
        }
    }

    fun logout() {
        // TODO: revoke authentication
    }
}