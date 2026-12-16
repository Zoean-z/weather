package com.skywhisper.weather.data.remote.dto.backend

import java.io.IOException
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException

/**
 * 自建 FastAPI 后端的统一响应结构：{ code, message, data }。
 *
 * 服务端约定：业务错误也返回 HTTP 200，客户端通过 [code] 判断成功与否。
 */
data class ApiResponseDto<T>(
    val code: Int = 0,
    val message: String = "",
    val data: T? = null
) {
    /** 是否业务成功。 */
    val isSuccess: Boolean get() = code == 200
}

/**
 * 后端业务异常，携带服务端返回的 code 与 message。
 */
class BackendApiException(
    val code: Int,
    override val message: String
) : Exception(message)

/**
 * 校验业务状态码并取出 data。
 *
 * @throws BackendApiException code 非 200 或 data 为空时抛出
 */
fun <T> ApiResponseDto<T>.requireData(): T {
    if (code != 200) {
        throw BackendApiException(code, message.ifBlank { "请求失败（code=$code）" })
    }
    return data ?: throw BackendApiException(code, message.ifBlank { "服务器未返回数据" })
}

/**
 * 仅校验业务状态码，适用于删除等 data 为 null 的接口。
 */
fun ApiResponseDto<*>.requireSuccess() {
    if (code != 200) {
        throw BackendApiException(code, message.ifBlank { "请求失败（code=$code）" })
    }
}

/**
 * 把网络/业务异常转换为适合直接提示给用户的异常。
 */
fun Throwable.toFriendlyException(): Throwable = when (this) {
    is BackendApiException -> this
    is HttpException -> IOException("服务器请求失败（HTTP ${code()}）", this)
    is IOException -> IOException("网络连接失败，请确认后端服务已启动", this)
    else -> this
}

/**
 * 统一的仓库层调用包装：成功返回 Result.success，失败返回 Result.failure，
 * 同时保留协程取消语义，避免把 CancellationException 当成业务失败吞掉。
 */
internal suspend fun <T> runBackendCall(block: suspend () -> T): Result<T> {
    return try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e.toFriendlyException())
    }
}
