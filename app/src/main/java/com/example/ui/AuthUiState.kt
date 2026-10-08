package com.example.ui

/**
 * State representing the SATARK Login screen form and actions.
 */
data class LoginUiState(
    val usernameInput: String = "",
    val passwordInput: String = "",
    val isPasswordVisible: Boolean = false,
    val usernameError: String? = null,
    val passwordError: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val showForgotPasswordDialog: Boolean = false
) {
    val isFormValid: Boolean
        get() = usernameInput.isNotBlank() &&
                usernameInput.trim().length >= 3 &&
                !usernameInput.contains(" ") &&
                passwordInput.isNotBlank() &&
                usernameError == null &&
                passwordError == null
}

/**
 * State representing the SATARK Signup screen form and actions.
 */
data class SignupUiState(
    val fullNameInput: String = "",
    val usernameInput: String = "",
    val emailInput: String = "",
    val phoneInput: String = "",
    val dobInput: String = "",
    val ageCalculated: Int? = null,
    val passwordInput: String = "",
    val confirmPasswordInput: String = "",
    val isPasswordVisible: Boolean = false,
    val isConfirmPasswordVisible: Boolean = false,
    val fullNameError: String? = null,
    val usernameError: String? = null,
    val emailError: String? = null,
    val phoneError: String? = null,
    val dobError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
) {
    val isFormValid: Boolean
        get() = fullNameInput.isNotBlank() &&
                fullNameError == null &&
                usernameInput.isNotBlank() &&
                usernameInput.trim().length >= 3 &&
                !usernameInput.contains(" ") &&
                usernameError == null &&
                emailInput.isNotBlank() &&
                emailError == null &&
                phoneInput.isNotBlank() &&
                phoneError == null &&
                dobInput.isNotBlank() &&
                dobError == null &&
                ageCalculated != null && ageCalculated >= 0 &&
                passwordInput.length >= 8 &&
                passwordError == null &&
                confirmPasswordInput.isNotBlank() &&
                confirmPasswordInput == passwordInput &&
                confirmPasswordError == null
}
