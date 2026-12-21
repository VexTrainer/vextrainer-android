package com.vextrainer.android.data.repository

import com.vextrainer.android.data.local.preferences.SecurePreferences
import com.vextrainer.android.data.remote.api.AuthApi
import com.vextrainer.android.data.remote.dto.auth.ChangePasswordRequestDto
import com.vextrainer.android.data.remote.dto.auth.LoginDataDto
import com.vextrainer.android.data.remote.dto.auth.LoginRequestDto
import com.vextrainer.android.data.remote.dto.auth.RegisterRequestDto
import com.vextrainer.android.data.remote.dto.auth.UpdateProfileRequestDto
import com.vextrainer.android.domain.model.auth.LoginData
import com.vextrainer.android.domain.model.auth.ExternalLoginException
import com.vextrainer.android.domain.model.auth.ExternalLoginResult
import com.vextrainer.android.domain.model.auth.toLoginData
import com.vextrainer.android.data.remote.dto.auth.ForgotPasswordRequestDto
import com.vextrainer.android.data.remote.dto.ApiResponse
import com.vextrainer.android.data.remote.dto.auth.ExternalLoginDataDto
import com.vextrainer.android.data.remote.dto.auth.ExternalLoginRequestDto
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val authApi: AuthApi,
    private val securePreferences: SecurePreferences,
    private val moshi: Moshi
) {

    suspend fun login(identifier: String, password: String): Result<LoginData> = safeCall {
        val response = authApi.login(LoginRequestDto(identifier, password))
        if (response.success && response.data != null) {
            saveSession(response.data)
            Result.success(response.data.toLoginData())
        } else Result.failure(Exception(response.message))
    }

    /**
     * Signs in with a Google (or Apple) ID token; the API creates the account
     * on first use. On failure the exception is an [ExternalLoginException]
     * carrying the API's result code when the server answered.
     */
    suspend fun externalLogin(
        provider: String,
        idToken: String,
        nonce: String?,
        fullName: String? = null
    ): Result<ExternalLoginResult> = safeCall {
        val response = authApi.externalLogin(ExternalLoginRequestDto(provider, idToken, nonce, fullName))
        val body = response.body() ?: response.errorBody()?.string()?.let { json ->
            try { externalAdapter.fromJson(json) } catch (_: Exception) { null }
        }
        val data = body?.data
        if (response.isSuccessful && body?.success == true && data != null) {
            saveSession(data.token, data.refreshToken, data.expiryDate, data.userId, data.userName, data.email)
            Result.success(ExternalLoginResult(data.toLoginData(), data.isNewUser))
        } else {
            Result.failure(ExternalLoginException(
                resultCode = body?.resultCode ?: -response.code(),
                message    = body?.message?.takeIf { it.isNotBlank() } ?: "Sign-in failed (HTTP ${response.code()})."
            ))
        }
    }

    private val externalAdapter by lazy {
        moshi.adapter<ApiResponse<ExternalLoginDataDto>>(
            Types.newParameterizedType(ApiResponse::class.java, ExternalLoginDataDto::class.java)
        )
    }

    suspend fun register(
        userName: String,
        email: String,
        phone: String?,
        password: String
    ): Result<LoginData> = safeCall {
        val response = authApi.register(RegisterRequestDto(userName, email, phone, password))
        if (response.success && response.data != null) {
            saveSession(response.data)
            Result.success(response.data.toLoginData())
        } else Result.failure(Exception(response.message))
    }

    suspend fun logout(): Result<Unit> = safeCall {
        // Clear the local session immediately — logout must always succeed locally
        // regardless of whether the server-side invalidation call succeeds.
        // This prevents the app from being stuck in a logged-in state if the API
        // returns 401 because the token is already expired.
        securePreferences.clearAll()
        try {
            authApi.logout()
        } catch (_: Exception) {
            // Best-effort: server-side token invalidation. Failure is silently ignored
            // because the local session has already been cleared.
        }
        Result.success(Unit)
    }

    suspend fun forgotPassword(email: String): Result<Unit> = safeCall {
        val response = authApi.forgotPassword(ForgotPasswordRequestDto(email))
        if (response.success) Result.success(Unit)
        else Result.failure(Exception(response.message))
    }

    suspend fun updateProfile(email: String?, phone: String?): Result<Unit> = safeCall {
        val response = authApi.updateProfile(UpdateProfileRequestDto(email, phone))
        if (response.success) Result.success(Unit)
        else Result.failure(Exception(response.message))
    }

    suspend fun changePassword(oldPassword: String, newPassword: String): Result<Unit> = safeCall {
        val response = authApi.changePassword(ChangePasswordRequestDto(oldPassword, newPassword))
        if (response.success) Result.success(Unit)
        else Result.failure(Exception(response.message))
    }

    // ── Accessors ─────────────────────────────────────────────────────────────

    /** Expiry-aware: returns false if the stored token has passed its expiry timestamp. */
    fun isLoggedIn(): Boolean  = securePreferences.isLoggedIn()
    fun getUserName(): String? = securePreferences.getUserName()
    fun getEmail(): String?    = securePreferences.getEmail()

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun saveSession(dto: LoginDataDto) =
        saveSession(dto.token, dto.refreshToken, dto.expiryDate, dto.userId, dto.userName, dto.email)

    private fun saveSession(
        token: String, refreshToken: String, expiryDate: String,
        userId: Int, userName: String, email: String
    ) {
        securePreferences.saveToken(token)
        securePreferences.saveRefreshToken(refreshToken)
        securePreferences.saveExpiryDate(expiryDate)
        securePreferences.saveUserId(userId)
        securePreferences.saveUserName(userName)
        securePreferences.saveEmail(email)
    }

    private inline fun <T> safeCall(block: () -> Result<T>): Result<T> = try {
        block()
    } catch (e: Exception) {
        Result.failure(e)
    }
}
