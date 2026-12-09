package com.skywhisper.weather.data.repository

import com.skywhisper.weather.model.UserInfo
import kotlinx.coroutines.flow.Flow

/**
 * 用户认证仓库契约接口。
 * 真实实现类：AuthRepositoryImpl（负责人：成员 C）。
 * 注意：本接口文件为冻结契约，严禁私自修改签名。
 */
interface AuthRepository {
    /** 持续观察当前登录用户信息（未登录时发射 null）。 */
    fun observeCurrentUser(): Flow<UserInfo?>

    /** 用户登录并持久化 JWT Token。 */
    suspend fun login(username: String, password: String): Result<UserInfo>

    /** 用户注册并自动登录。 */
    suspend fun register(username: String, password: String, nickname: String): Result<UserInfo>

    /** 退出登录并清除本地 Token。 */
    suspend fun logout()
}
