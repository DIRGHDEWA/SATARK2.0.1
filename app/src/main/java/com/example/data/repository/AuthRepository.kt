package com.example.data.repository

import com.example.data.model.User
import com.example.data.model.UserSession
import kotlinx.coroutines.flow.Flow

/**
 * Authentication repository interface.
 *
 * Designed for clean substitution when connecting to the Node.js + MongoDB backend:
 * - POST /auth/signup
 * - POST /auth/login
 * - POST /auth/verify-phone
 * - POST /auth/forgot-password
 * - POST /auth/logout
 */
interface AuthRepository {
    /**
     * Observable stream of the current local authentication session.
     */
    val sessionFlow: Flow<UserSession>

    /**
     * Authenticate user credentials.
     * Currently tests navigation flow locally; will invoke POST /auth/login on Node.js backend.
     */
    suspend fun login(username: String, password: String): Result<User>

    /**
     * Register a new user.
     * Currently tests navigation flow locally; will invoke POST /auth/signup on Node.js backend.
     */
    suspend fun signup(user: User, password: String): Result<User>

    /**
     * Terminate the local authentication session.
     */
    suspend fun logout()

    /**
     * Get the active session synchronously in coroutine scope.
     */
    suspend fun getCurrentSession(): UserSession
}
