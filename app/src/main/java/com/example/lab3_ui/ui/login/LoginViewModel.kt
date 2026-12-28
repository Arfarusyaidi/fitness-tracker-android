package com.example.lab3_ui.ui.login

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import android.util.Patterns
import com.example.lab3_ui.data.LoginRepository
import com.example.lab3_ui.data.Result

import com.example.lab3_ui.R

class LoginViewModel(private val loginRepository: LoginRepository) : ViewModel() {

    private val _loginForm = MutableLiveData<LoginFormState>()
    val loginFormState: LiveData<LoginFormState> = _loginForm

    private val _loginResult = MutableLiveData<LoginResult>()
    val loginResult: LiveData<LoginResult> = _loginResult

    fun login(username: String, password: String) {
        // can be launched in a separate asynchronous job
        val result = loginRepository.login(username, password)

        if (result is Result.Success) {
            _loginResult.value =
                LoginResult(success = LoggedInUserView(displayName = result.data.displayName))
        } else {
            _loginResult.value = LoginResult(error = R.string.login_failed)
        }
    }

    fun loginDataChanged(username: String, password: String) {
        val usernameErr = if (username.isNotEmpty() && !isUserNameValid(username)) {
            R.string.invalid_username
        } else {
            null
        }
        val passwordErr = if (password.isNotEmpty() && !isPasswordValid(password)) {
            R.string.invalid_password
        } else {
            null
        }
        val valid = isUserNameValid(username) && isPasswordValid(password)
        _loginForm.value = LoginFormState(
            usernameError = usernameErr,
            passwordError = passwordErr,
            isDataValid = valid
        )
    }

    // A placeholder username validation check
    private fun isUserNameValid(username: String): Boolean {
        return if (username.contains('@')) {
            Patterns.EMAIL_ADDRESS.matcher(username).matches()
        } else {
            username.isNotBlank()
        }
    }

    // A placeholder password validation check
    private fun isPasswordValid(password: String): Boolean {
        return password.length > 5
    }
}