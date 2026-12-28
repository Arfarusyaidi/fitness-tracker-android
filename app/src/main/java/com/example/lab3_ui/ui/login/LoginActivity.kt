package com.example.lab3_ui.ui.login

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.edit
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import com.example.lab3_ui.MainActivity
import com.example.lab3_ui.R
import com.example.lab3_ui.SharedPrefActivity
import com.example.lab3_ui.databinding.ActivityLoginBinding

class LoginActivity : AppCompatActivity() {

    private lateinit var loginViewModel: LoginViewModel
    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Skip login screen if user already has an active session
        val prefs = getSharedPreferences(SharedPrefActivity.PREFS_NAME, MODE_PRIVATE)
        val isLoggedIn = prefs.getBoolean(SharedPrefActivity.KEY_IS_LOGGED_IN, false)
        val savedUser = prefs.getString(SharedPrefActivity.KEY_USERNAME, null)
        if (isLoggedIn && !savedUser.isNullOrBlank()) {
            navigateToDashboard()
            return
        }

        enableEdgeToEdge()

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom)
            binding.topAppBar.setPadding(
                binding.topAppBar.paddingLeft,
                systemBars.top,
                binding.topAppBar.paddingRight,
                binding.topAppBar.paddingBottom
            )
            insets
        }

        binding.btnBack.visibility = if (isTaskRoot) View.GONE else View.VISIBLE
        binding.btnBack.setOnClickListener {
            finish()
        }

        val username = binding.username
        val password = binding.password
        val login = binding.login
        val loading = binding.loading
        login.alpha = 0.5f

        loginViewModel = ViewModelProvider(this, LoginViewModelFactory())[LoginViewModel::class.java]

        loginViewModel.loginFormState.observe(this@LoginActivity, Observer {
            val loginState = it ?: return@Observer

            login.isEnabled = loginState.isDataValid
            login.alpha = if (loginState.isDataValid) 1.0f else 0.5f

            binding.usernameInputLayout.error = loginState.usernameError?.let { err -> getString(err) }
            binding.passwordInputLayout.error = loginState.passwordError?.let { err -> getString(err) }
        })

        loginViewModel.loginResult.observe(this@LoginActivity, Observer {
            val loginResult = it ?: return@Observer

            loading.visibility = View.GONE
            if (loginResult.error != null) {
                showLoginFailed(loginResult.error)
            }
            if (loginResult.success != null) {
                updateUiWithUser(loginResult.success)
            }
            setResult(Activity.RESULT_OK)
        })

        username.afterTextChanged {
            loginViewModel.loginDataChanged(
                username.text.toString(),
                password.text.toString()
            )
        }

        password.afterTextChanged {
            loginViewModel.loginDataChanged(
                username.text.toString(),
                password.text.toString()
            )
        }

        password.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE && login.isEnabled) {
                loading.visibility = View.VISIBLE
                loginViewModel.login(
                    username.text.toString(),
                    password.text.toString()
                )
            }
            false
        }

        login.setOnClickListener {
            loading.visibility = View.VISIBLE
            loginViewModel.login(username.text.toString(), password.text.toString())
        }
    }

    private fun updateUiWithUser(model: LoggedInUserView) {
        val prefs = getSharedPreferences(SharedPrefActivity.PREFS_NAME, MODE_PRIVATE)
        prefs.edit {
            putString(SharedPrefActivity.KEY_USERNAME, model.displayName)
            putBoolean(SharedPrefActivity.KEY_IS_LOGGED_IN, true)
        }

        val welcome = getString(R.string.welcome)
        Toast.makeText(
            applicationContext,
            "$welcome ${model.displayName}",
            Toast.LENGTH_SHORT
        ).show()

        navigateToDashboard()
    }

    private fun navigateToDashboard() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    private fun showLoginFailed(@StringRes errorString: Int) {
        Toast.makeText(applicationContext, errorString, Toast.LENGTH_SHORT).show()
    }
}

fun EditText.afterTextChanged(afterTextChanged: (String) -> Unit) {
    this.addTextChangedListener(object : TextWatcher {
        override fun afterTextChanged(editable: Editable?) {
            afterTextChanged.invoke(editable.toString())
        }

        override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {}

        override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {}
    })
}
