package com.vextrainer.android.data.remote.dto.auth

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class LoginRequestDto(
    val identifier: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class RegisterRequestDto(
    val userName: String,
    val email: String,
    val phone: String?,
    val password: String
)

@JsonClass(generateAdapter = true)
data class RefreshTokenRequestDto(
    val refreshToken: String
)

@JsonClass(generateAdapter = true)
data class UpdateProfileRequestDto(
    val email: String?,
    val phone: String?
)

@JsonClass(generateAdapter = true)
data class ChangePasswordRequestDto(
    val oldPassword: String,
    val newPassword: String
)

@JsonClass(generateAdapter = true)
data class LoginDataDto(
    val userId: Int,
    val userName: String,
    val email: String,
    val token: String,
    val refreshToken: String,
    val expiryDate: String,
    val roleName: String
)

@JsonClass(generateAdapter = true)
data class ForgotPasswordRequestDto(
    val email: String
)

/**
 * POST /Auth/external: sign in, or sign up, with a Google (or Apple) ID token.
 * fullName is sent only when the API asked for a name (result code 4).
 */
@JsonClass(generateAdapter = true)
data class ExternalLoginRequestDto(
    val provider: String,
    val idToken: String,
    val nonce: String?,
    val fullName: String? = null
)

/** Same tokens as Auth/login, plus whether this sign-in created the account. */
@JsonClass(generateAdapter = true)
data class ExternalLoginDataDto(
    val userId: Int,
    val userName: String,
    val email: String,
    val token: String,
    val refreshToken: String,
    val expiryDate: String,
    val roleName: String,
    val isNewUser: Boolean = false
)
