package com.example.ui

import android.app.Application
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.User
import com.example.data.model.UserSession
import com.example.data.repository.AuthRepository
import com.example.data.repository.LocalAuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

/**
 * ViewModel managing authentication state, form validations,
 * local session persistence via DataStore, and prepared for future
 * Node.js + MongoDB backend endpoints.
 */
class AuthViewModel @JvmOverloads constructor(
    application: Application,
    private val authRepository: AuthRepository = LocalAuthRepository(application)
) : AndroidViewModel(application) {

    val session: StateFlow<UserSession> = authRepository.sessionFlow
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            UserSession(isLoggedIn = false)
        )

    private val _loginState = MutableStateFlow(LoginUiState())
    val loginState: StateFlow<LoginUiState> = _loginState.asStateFlow()

    private val _signupState = MutableStateFlow(SignupUiState())
    val signupState: StateFlow<SignupUiState> = _signupState.asStateFlow()

    // ==================== LOGIN ACTIONS ====================

    fun onLoginUsernameChange(value: String) {
        val filtered = value.filter { !it.isWhitespace() }
        val error = validateUsername(filtered)
        _loginState.update {
            it.copy(
                usernameInput = filtered,
                usernameError = if (filtered.isEmpty()) null else error,
                errorMessage = null
            )
        }
    }

    fun onLoginPasswordChange(value: String) {
        _loginState.update {
            it.copy(
                passwordInput = value,
                passwordError = if (value.isEmpty()) "Password cannot be empty" else null,
                errorMessage = null
            )
        }
    }

    fun toggleLoginPasswordVisibility() {
        _loginState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun openForgotPasswordDialog() {
        _loginState.update { it.copy(showForgotPasswordDialog = true) }
    }

    fun dismissForgotPasswordDialog() {
        _loginState.update { it.copy(showForgotPasswordDialog = false) }
    }

    fun setPrefilledLoginUsername(username: String, message: String? = null) {
        _loginState.update {
            it.copy(
                usernameInput = username,
                usernameError = null,
                passwordInput = "",
                passwordError = null,
                successMessage = message,
                errorMessage = null
            )
        }
    }

    fun login(onSuccess: () -> Unit) {
        val state = _loginState.value
        val usernameErr = validateUsername(state.usernameInput)
        val passwordErr = if (state.passwordInput.isBlank()) "Password cannot be empty" else null

        if (usernameErr != null || passwordErr != null) {
            _loginState.update {
                it.copy(
                    usernameError = usernameErr,
                    passwordError = passwordErr
                )
            }
            return
        }

        _loginState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            val result = authRepository.login(state.usernameInput, state.passwordInput)
            _loginState.update { it.copy(isLoading = false) }
            result.fold(
                onSuccess = {
                    _loginState.update { it.copy(successMessage = "Welcome, ${it.usernameInput}!") }
                    onSuccess()
                },
                onFailure = { error ->
                    _loginState.update { it.copy(errorMessage = error.localizedMessage ?: "Login failed. Please check credentials.") }
                }
            )
        }
    }

    // ==================== SIGNUP ACTIONS ====================

    fun onSignupFullNameChange(value: String) {
        val error = if (value.isBlank()) "Full name cannot be empty" else null
        _signupState.update {
            it.copy(
                fullNameInput = value,
                fullNameError = if (value.isEmpty()) null else error,
                errorMessage = null
            )
        }
    }

    fun onSignupUsernameChange(value: String) {
        val filtered = value.filter { !it.isWhitespace() }
        val error = validateUsername(filtered)
        _signupState.update {
            it.copy(
                usernameInput = filtered,
                usernameError = if (filtered.isEmpty()) null else error,
                errorMessage = null
            )
        }
    }

    fun onSignupEmailChange(value: String) {
        val trimmed = value.trim()
        val error = if (trimmed.isEmpty()) {
            null
        } else if (!Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()) {
            "Please enter a valid email address (e.g. user@example.com)"
        } else {
            null
        }
        _signupState.update {
            it.copy(
                emailInput = trimmed,
                emailError = error,
                errorMessage = null
            )
        }
    }

    fun onSignupPhoneChange(value: String) {
        val digitsOnly = value.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }
        val numericCount = digitsOnly.count { it.isDigit() }
        val error = if (numericCount in 1..9) {
            "Please enter a valid phone number (at least 10 digits)"
        } else {
            null
        }
        _signupState.update {
            it.copy(
                phoneInput = digitsOnly,
                phoneError = error,
                errorMessage = null
            )
        }
    }

    fun onSignupDobSelected(year: Int, monthZeroIndexed: Int, dayOfMonth: Int) {
        val today = Calendar.getInstance()
        val selectedCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroIndexed)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (selectedCal.after(today)) {
            _signupState.update {
                it.copy(
                    dobInput = String.format(Locale.US, "%02d / %02d / %04d", dayOfMonth, monthZeroIndexed + 1, year),
                    ageCalculated = null,
                    dobError = "Date of birth cannot be in the future"
                )
            }
            return
        }

        var age = today.get(Calendar.YEAR) - selectedCal.get(Calendar.YEAR)
        if (today.get(Calendar.DAY_OF_YEAR) < selectedCal.get(Calendar.DAY_OF_YEAR)) {
            age--
        }

        val formattedDob = String.format(Locale.US, "%02d / %02d / %04d", dayOfMonth, monthZeroIndexed + 1, year)
        _signupState.update {
            it.copy(
                dobInput = formattedDob,
                ageCalculated = age,
                dobError = null,
                errorMessage = null
            )
        }
    }

    fun onSignupPasswordChange(value: String) {
        val error = when {
            value.isEmpty() -> null
            value.length < 8 -> "Password must be at least 8 characters"
            else -> null
        }
        val confirmError = if (_signupState.value.confirmPasswordInput.isNotEmpty() && _signupState.value.confirmPasswordInput != value) {
            "Passwords do not match"
        } else {
            null
        }
        _signupState.update {
            it.copy(
                passwordInput = value,
                passwordError = error,
                confirmPasswordError = confirmError,
                errorMessage = null
            )
        }
    }

    fun onSignupConfirmPasswordChange(value: String) {
        val error = when {
            value.isEmpty() -> null
            value != _signupState.value.passwordInput -> "Passwords do not match"
            else -> null
        }
        _signupState.update {
            it.copy(
                confirmPasswordInput = value,
                confirmPasswordError = error,
                errorMessage = null
            )
        }
    }

    fun toggleSignupPasswordVisibility() {
        _signupState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun toggleSignupConfirmPasswordVisibility() {
        _signupState.update { it.copy(isConfirmPasswordVisible = !it.isConfirmPasswordVisible) }
    }

    fun signup(onSuccess: (registeredUsername: String) -> Unit) {
        val state = _signupState.value

        val fnErr = if (state.fullNameInput.isBlank()) "Full Name is required" else null
        val unErr = validateUsername(state.usernameInput)
        val emErr = if (state.emailInput.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(state.emailInput).matches()) {
            "Valid email is required"
        } else null
        val phErr = if (state.phoneInput.filter { it.isDigit() }.length < 10) {
            "Valid 10-digit phone number is required"
        } else null
        val dobErr = if (state.dobInput.isBlank() || state.ageCalculated == null) {
            "Date of birth selection is required"
        } else null
        val pwErr = if (state.passwordInput.length < 8) "Password must be at least 8 characters" else null
        val cpwErr = if (state.confirmPasswordInput != state.passwordInput) "Passwords do not match" else null

        if (fnErr != null || unErr != null || emErr != null || phErr != null || dobErr != null || pwErr != null || cpwErr != null) {
            _signupState.update {
                it.copy(
                    fullNameError = fnErr,
                    usernameError = unErr,
                    emailError = emErr,
                    phoneError = phErr,
                    dobError = dobErr,
                    passwordError = pwErr,
                    confirmPasswordError = cpwErr
                )
            }
            return
        }

        _signupState.update { it.copy(isLoading = true, errorMessage = null) }

        val newUser = User(
            name = state.fullNameInput.trim(),
            username = state.usernameInput.trim(),
            email = state.emailInput.trim(),
            phoneNumber = state.phoneInput.trim(),
            dateOfBirth = state.dobInput.trim(),
            age = state.ageCalculated ?: 0
        )

        viewModelScope.launch {
            val result = authRepository.signup(newUser, state.passwordInput)
            _signupState.update { it.copy(isLoading = false) }
            result.fold(
                onSuccess = { createdUser ->
                    // Clear signup form
                    _signupState.value = SignupUiState()
                    // Set prefilled login username
                    setPrefilledLoginUsername(
                        username = createdUser.username,
                        message = "Account created successfully! Please login with your password."
                    )
                    onSuccess(createdUser.username)
                },
                onFailure = { error ->
                    _signupState.update {
                        it.copy(errorMessage = error.localizedMessage ?: "Registration failed. Please try again.")
                    }
                }
            )
        }
    }

    // ==================== LOGOUT ACTION ====================

    fun logout(onComplete: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            _loginState.value = LoginUiState()
            _signupState.value = SignupUiState()
            onComplete()
        }
    }

    // ==================== HELPERS ====================

    private fun validateUsername(username: String): String? {
        if (username.isBlank()) return "Username cannot be empty"
        if (username.contains(" ")) return "Username cannot contain spaces"
        if (username.length < 3) return "Username must be at least 3 characters"
        if (!username.matches(Regex("^[a-zA-Z0-9_]+$"))) {
            return "Only letters, numbers, and underscores are allowed"
        }
        return null
    }
}
