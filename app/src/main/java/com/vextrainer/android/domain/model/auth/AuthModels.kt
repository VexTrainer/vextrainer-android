package com.vextrainer.android.domain.model.auth

import com.vextrainer.android.data.remote.dto.auth.ExternalLoginDataDto
import com.vextrainer.android.data.remote.dto.auth.LoginDataDto

data class LoginData(
    val userId: Int,
    val userName: String,
    val email: String,
    val roleName: String
)

fun LoginDataDto.toLoginData() = LoginData(
    userId   = userId,
    userName = userName,
    email    = email,
    roleName = roleName
)


fun ExternalLoginDataDto.toLoginData() = LoginData(
    userId   = userId,
    userName = userName,
    email    = email,
    roleName = roleName
)

/** A successful Google / Apple sign-in. */
data class ExternalLoginResult(
    val user: LoginData,
    val isNewUser: Boolean
)

/**
 * A failed Google / Apple sign-in. [resultCode] is the API's code
 * (see [ExternalLoginCodes]), or minus the HTTP status when the body
 * couldn't be read.
 */
class ExternalLoginException(val resultCode: Int, message: String) : Exception(message)

/** Result codes of POST /Auth/external (ExternalAuthController in the API). */
object ExternalLoginCodes {
    const val NOT_ACTIVE     = 2
    const val NAME_REQUIRED  = 4
    const val PROVIDER_OFF   = 5
    const val TOKEN_REJECTED = 6
}
