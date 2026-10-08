package com.example.data.model

/**
 * Frontend representation of a registered SATARK user.
 * Passwords are deliberately excluded from local model persistence,
 * as authentication credentials will be verified by the Node.js + MongoDB backend.
 */
data class User(
    val name: String = "",
    val username: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val dateOfBirth: String = "",
    val age: Int = 0
)

/**
 * Active local session state maintained via Android DataStore.
 */
data class UserSession(
    val isLoggedIn: Boolean = false,
    val username: String = "",
    val user: User? = null
)
