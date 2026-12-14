package com.example.data

data class LoginValidationResult(
    val isValid: Boolean,
    val emailError: String? = null,
    val passwordError: String? = null
)

data class RegistrationValidationResult(
    val isValid: Boolean,
    val fullNameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val termsError: String? = null
)

data class PasswordUpdateValidationResult(
    val isValid: Boolean,
    val currentPasswordError: String? = null,
    val newPasswordError: String? = null,
    val confirmPasswordError: String? = null
)

object AuthValidator {

    private val EMAIL_REGEX = Regex(
        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    )

    fun isValidEmail(email: String): Boolean {
        val trimmed = email.trim()
        return trimmed.isNotEmpty() && trimmed.length <= 160 && EMAIL_REGEX.matches(trimmed)
    }

    fun validateEmail(email: String): String? {
        return if (isValidEmail(email)) null else "Enter a valid email address"
    }

    fun validateLogin(email: String, password: String): LoginValidationResult {
        val emailErr = validateEmail(email)
        val passwordErr = if (password.isBlank()) {
            "Enter your password"
        } else {
            null
        }
        return LoginValidationResult(
            isValid = emailErr == null && passwordErr == null,
            emailError = emailErr,
            passwordError = passwordErr
        )
    }

    fun validateRegistration(
        fullName: String,
        email: String,
        password: String,
        confirmPassword: String,
        agreedToTerms: Boolean
    ): RegistrationValidationResult {
        val cleanName = fullName.trim()
        val nameErr = when {
            cleanName.length < 2 -> "Enter your full name"
            cleanName.length > 100 -> "Full name must be 100 characters or fewer"
            else -> null
        }
        val emailErr = validateEmail(email)
        val hasDigit = password.any { it.isDigit() }
        val hasLetter = password.any { it.isLetter() }
        val passwordErr = if (password.length < 8 || !hasDigit || !hasLetter) {
            "Use at least 8 characters with letters and a number"
        } else {
            null
        }
        val confirmErr = when {
            confirmPassword.isBlank() -> "Confirm your password"
            confirmPassword != password -> "Passwords do not match"
            else -> null
        }
        val termsErr = if (!agreedToTerms) {
            "Please agree to the Terms of Service and Privacy Policy."
        } else {
            null
        }
        return RegistrationValidationResult(
            isValid = nameErr == null && emailErr == null && passwordErr == null && confirmErr == null && termsErr == null,
            fullNameError = nameErr,
            emailError = emailErr,
            passwordError = passwordErr,
            confirmPasswordError = confirmErr,
            termsError = termsErr
        )
    }

    fun validatePasswordUpdate(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ): PasswordUpdateValidationResult {
        val currentErr = if (currentPassword.isBlank()) {
            "Enter your current password"
        } else {
            null
        }
        val hasDigit = newPassword.any { it.isDigit() }
        val hasLetter = newPassword.any { it.isLetter() }
        val newErr = when {
            newPassword.length < 8 || !hasDigit || !hasLetter ->
                "Use at least 8 characters with letters and a number"
            newPassword == currentPassword ->
                "New password must differ from your current password"
            else -> null
        }
        val confirmErr = if (confirmPassword != newPassword) {
            "Passwords do not match"
        } else {
            null
        }
        return PasswordUpdateValidationResult(
            isValid = currentErr == null && newErr == null && confirmErr == null,
            currentPasswordError = currentErr,
            newPasswordError = newErr,
            confirmPasswordError = confirmErr
        )
    }

    fun sanitizeFirestoreId(rawId: String, fallbackPrefix: String = "scan"): String {
        val sanitized = rawId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").trim('_')
        val base = sanitized.ifBlank { "${fallbackPrefix}_${System.currentTimeMillis()}" }
        return base.take(128)
    }
}
