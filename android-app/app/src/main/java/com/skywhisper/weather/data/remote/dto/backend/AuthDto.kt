package com.skywhisper.weather.data.remote.dto.backend

import com.google.gson.annotations.SerializedName

/**
 * 注册请求 DTO，字段与后端 /api/v1/auth/register 保持一致。
 */
data class RegisterRequestDto(
    val username: String,
    val password: String,
    val nickname: String
)

/**
 * 登录请求 DTO，字段与后端 /api/v1/auth/login 保持一致。
 */
data class LoginRequestDto(
    val username: String,
    val password: String
)

/**
 * 登录/注册成功后的用户数据 DTO。
 */
data class AuthDataDto(
    @SerializedName("user_id")
    val userId: Long,
    val username: String,
    val nickname: String,
    @SerializedName("access_token")
    val accessToken: String
)
