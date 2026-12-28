package com.example.lab3_ui

import com.example.lab3_ui.data.LoginDataSource
import com.example.lab3_ui.data.LoginRepository
import com.example.lab3_ui.data.Result
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LoginLogicTest {

    @Test
    fun loginWithEmailExtractsDisplayName() {
        val repository = LoginRepository(LoginDataSource())

        val result = repository.login("alex@garmin.com", "123456")

        assertTrue(result is Result.Success)
        val user = (result as Result.Success).data
        assertEquals("alex", user.displayName)
        assertTrue(repository.isLoggedIn)
    }

    @Test
    fun loginWithUsernameTrimsWhitespace() {
        val repository = LoginRepository(LoginDataSource())

        val result = repository.login("  zafran  ", "123456")

        assertTrue(result is Result.Success)
        val user = (result as Result.Success).data
        assertEquals("zafran", user.displayName)
        assertEquals(user, repository.user)
    }

    @Test
    fun logoutClearsCachedUser() {
        val repository = LoginRepository(LoginDataSource())
        repository.login("alex@garmin.com", "123456")
        assertTrue(repository.isLoggedIn)

        repository.logout()

        assertFalse(repository.isLoggedIn)
        assertNull(repository.user)
    }
}
