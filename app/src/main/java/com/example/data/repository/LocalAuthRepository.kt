package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.User
import com.example.data.model.UserSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.authDataStore: DataStore<Preferences> by preferencesDataStore(name = "satark_auth_session")

/**
 * Local DataStore implementation of [AuthRepository].
 *
 * Persists session state (isLoggedIn) and public profile attributes.
 * Plain-text passwords and mock tokens are strictly NEVER stored locally.
 *
 * Once the Node.js + Express + MongoDB backend is ready, this repository
 * will be swapped or backed with Retrofit network calls while preserving the same
 * [sessionFlow] and method contracts.
 */
class LocalAuthRepository(private val context: Context) : AuthRepository {

    private object PreferencesKeys {
        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val USERNAME = stringPreferencesKey("username")
        val FULL_NAME = stringPreferencesKey("full_name")
        val EMAIL = stringPreferencesKey("email")
        val PHONE_NUMBER = stringPreferencesKey("phone_number")
        val DATE_OF_BIRTH = stringPreferencesKey("date_of_birth")
        val AGE = intPreferencesKey("age")
    }

    override val sessionFlow: Flow<UserSession> = context.authDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            val isLoggedIn = preferences[PreferencesKeys.IS_LOGGED_IN] ?: false
            val username = preferences[PreferencesKeys.USERNAME] ?: ""
            val user = if (username.isNotBlank()) {
                User(
                    name = preferences[PreferencesKeys.FULL_NAME] ?: username,
                    username = username,
                    email = preferences[PreferencesKeys.EMAIL] ?: "",
                    phoneNumber = preferences[PreferencesKeys.PHONE_NUMBER] ?: "",
                    dateOfBirth = preferences[PreferencesKeys.DATE_OF_BIRTH] ?: "",
                    age = preferences[PreferencesKeys.AGE] ?: 0
                )
            } else {
                null
            }
            UserSession(
                isLoggedIn = isLoggedIn,
                username = username,
                user = user
            )
        }

    /**
     * Temporary local authentication handler for UI navigation testing.
     * Future endpoint: POST /auth/login -> { token, user }
     */
    override suspend fun login(username: String, password: String): Result<User> {
        return try {
            val trimmedUser = username.trim()
            val current = getCurrentSession()
            val existing = current.user

            val userToSave = if (existing != null && existing.username.equals(trimmedUser, ignoreCase = true)) {
                existing
            } else {
                User(
                    name = trimmedUser.replaceFirstChar { it.uppercase() },
                    username = trimmedUser,
                    email = if (existing?.email?.isNotBlank() == true) existing.email else "$trimmedUser@satark.app",
                    phoneNumber = if (existing?.phoneNumber?.isNotBlank() == true) existing.phoneNumber else "+91 98765 00000",
                    dateOfBirth = if (existing?.dateOfBirth?.isNotBlank() == true) existing.dateOfBirth else "01/01/2000",
                    age = if (existing != null && existing.age > 0) existing.age else 24
                )
            }

            context.authDataStore.edit { prefs ->
                prefs[PreferencesKeys.IS_LOGGED_IN] = true
                prefs[PreferencesKeys.USERNAME] = userToSave.username
                prefs[PreferencesKeys.FULL_NAME] = userToSave.name
                prefs[PreferencesKeys.EMAIL] = userToSave.email
                prefs[PreferencesKeys.PHONE_NUMBER] = userToSave.phoneNumber
                prefs[PreferencesKeys.DATE_OF_BIRTH] = userToSave.dateOfBirth
                prefs[PreferencesKeys.AGE] = userToSave.age
            }
            Result.success(userToSave)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Temporary local signup handler for UI navigation testing.
     * Registers profile and keeps user ready for login.
     * Future endpoint: POST /auth/signup -> { message, user }
     */
    override suspend fun signup(user: User, password: String): Result<User> {
        return try {
            context.authDataStore.edit { prefs ->
                prefs[PreferencesKeys.USERNAME] = user.username.trim()
                prefs[PreferencesKeys.FULL_NAME] = user.name.trim()
                prefs[PreferencesKeys.EMAIL] = user.email.trim()
                prefs[PreferencesKeys.PHONE_NUMBER] = user.phoneNumber.trim()
                prefs[PreferencesKeys.DATE_OF_BIRTH] = user.dateOfBirth
                prefs[PreferencesKeys.AGE] = user.age
                // Prompt navigation sequence: SIGN UP -> Account created -> LOGIN -> SATARK HOME
                // Maintain isLoggedIn = false until LOGIN button is clicked
                prefs[PreferencesKeys.IS_LOGGED_IN] = false
            }
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun logout() {
        context.authDataStore.edit { prefs ->
            prefs[PreferencesKeys.IS_LOGGED_IN] = false
        }
    }

    override suspend fun getCurrentSession(): UserSession {
        return sessionFlow.first()
    }
}
