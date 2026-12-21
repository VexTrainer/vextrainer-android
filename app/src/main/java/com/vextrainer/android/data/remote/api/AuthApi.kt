package com.vextrainer.android.data.remote.api

import com.vextrainer.android.data.remote.dto.ApiResponse
import com.vextrainer.android.data.remote.dto.auth.ForgotPasswordRequestDto
import com.vextrainer.android.data.remote.dto.auth.LoginDataDto
import com.vextrainer.android.data.remote.dto.auth.LoginRequestDto
import com.vextrainer.android.data.remote.dto.auth.RefreshTokenRequestDto
import com.vextrainer.android.data.remote.dto.auth.RegisterRequestDto
import com.vextrainer.android.data.remote.dto.auth.UpdateProfileRequestDto
import com.vextrainer.android.data.remote.dto.auth.ChangePasswordRequestDto
import com.vextrainer.android.data.remote.dto.auth.ExternalLoginDataDto
import com.vextrainer.android.data.remote.dto.auth.ExternalLoginRequestDto
import retrofit2.Response
import retrofit2.http.PUT
import retrofit2.http.Body
import retrofit2.http.POST

interface AuthApi {

    @POST("Auth/register")
    suspend fun register(
        @Body request: RegisterRequestDto
    ): ApiResponse<LoginDataDto>

    @POST("Auth/login")
    suspend fun login(
        @Body request: LoginRequestDto
    ): ApiResponse<LoginDataDto>

    /**
     * Google / Apple sign-in. Returns the raw Response because the result code
     * in the body matters on errors too (4 = name required, 2 = not active).
     */
    @POST("Auth/external")
    suspend fun externalLogin(
        @Body request: ExternalLoginRequestDto
    ): Response<ApiResponse<ExternalLoginDataDto>>

    @POST("Auth/refresh")
    suspend fun refreshToken(
        @Body request: RefreshTokenRequestDto
    ): ApiResponse<LoginDataDto>

    @POST("Auth/logout")
    suspend fun logout(): ApiResponse<Any?>

    @POST("Auth/forgot-password")
    suspend fun forgotPassword(
        @Body request: ForgotPasswordRequestDto
    ): ApiResponse<Any?>

    @PUT("Auth/profile")
    suspend fun updateProfile(
        @Body request: UpdateProfileRequestDto
    ): ApiResponse<Any?>

    @POST("Auth/change-password")
    suspend fun changePassword(
        @Body request: ChangePasswordRequestDto
    ): ApiResponse<Any?>
}