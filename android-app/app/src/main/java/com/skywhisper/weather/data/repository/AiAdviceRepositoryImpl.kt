package com.skywhisper.weather.data.repository

import android.content.Context
import com.google.gson.Gson
import com.skywhisper.weather.data.remote.BackendApiService
import com.skywhisper.weather.data.remote.dto.backend.AiAdviceRequestDto
import com.skywhisper.weather.data.remote.dto.backend.requireData
import com.skywhisper.weather.data.remote.dto.backend.runBackendCall
import com.skywhisper.weather.model.AiAdvice
import com.skywhisper.weather.model.WeatherBundle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * AI 生活建议本地缓存抽象。
 *
 * 这样定义的好处：并行开发阶段由成员 C 自己提供 DataStore/SharedPreferences 实现，
 * 不依赖成员 B 尚未合并的 Room AiAdviceDao；后续如需写入 Room，只需新增一个适配器实现。
 */
interface AiAdviceCache {
    /** 观察指定城市的最新缓存建议。 */
    fun observe(cityId: String): Flow<AiAdvice?>

    /** 写入/覆盖指定城市的最新建议。 */
    suspend fun put(advice: AiAdvice)
}

/**
 * 基于 SharedPreferences + Gson 的轻量缓存实现。
 *
 * 以 cityId 为 key 保存整条 AiAdvice JSON，进程重启后仍可恢复，
 * 满足“离线/短期内避免重复消耗 Token”的课程设计需求。
 */
class PrefsAiAdviceCache(context: Context) : AiAdviceCache {

    private val preferences = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    private val cacheFlow = MutableStateFlow(loadAll())

    override fun observe(cityId: String): Flow<AiAdvice?> =
        cacheFlow.map { cache -> cache[cityId] }

    override suspend fun put(advice: AiAdvice) {
        cacheFlow.update { cache -> cache + (advice.cityId to advice) }
        preferences.edit()
            .putString(advice.cityId, gson.toJson(advice))
            .apply()
    }

    private fun loadAll(): Map<String, AiAdvice> {
        return preferences.all.mapNotNull { (_, value) ->
            val json = value as? String ?: return@mapNotNull null
            runCatching { gson.fromJson(json, AiAdvice::class.java) }.getOrNull()
        }.associateBy { it.cityId }
    }

    private companion object {
        const val PREFS_NAME = "skywhisper_ai_advice"
    }
}

/**
 * 大模型智能生活建议仓库实现（负责人：成员 C）。
 *
 * 请求发出前会把 [WeatherBundle] 转换成后端约定的扁平字段；
 * 后端在大模型超时/未配置 Key 时会返回规则引擎结果，客户端无需额外兜底。
 * 生成成功后立即写入本地缓存，供 [observeCachedAdvice] 订阅。
 */
class AiAdviceRepositoryImpl(
    private val api: BackendApiService,
    private val cache: AiAdviceCache
) : AiAdviceRepository {

    /**
     * 便捷构造器：成员 A 在 AppContainer 中可直接传入 applicationContext，
     * 无需手动创建缓存对象。
     */
    constructor(api: BackendApiService, context: Context) : this(
        api = api,
        cache = PrefsAiAdviceCache(context)
    )

    override fun observeCachedAdvice(cityId: String): Flow<AiAdvice?> =
        cache.observe(cityId)

    override suspend fun generateAdvice(
        bundle: WeatherBundle,
        preferenceTag: String
    ): Result<AiAdvice> = runBackendCall {
        val now = bundle.now
        val today = bundle.daily.firstOrNull()
        val tomorrow = bundle.daily.getOrNull(1)

        val request = AiAdviceRequestDto(
            cityName = bundle.city.name,
            temp = now?.temp?.toString() ?: "--",
            feelsLike = now?.feelsLike?.toString() ?: "--",
            weatherText = now?.text ?: "--",
            humidity = now?.humidity?.toString() ?: "--",
            windDir = now?.windDir ?: "--",
            windScale = now?.windScale ?: "--",
            aqiCategory = now?.aqiCategory,
            todayMax = today?.tempMax?.toString() ?: "--",
            todayMin = today?.tempMin?.toString() ?: "--",
            tomorrowSummary = tomorrow?.let {
                "${it.textDay}，${it.tempMin}℃~${it.tempMax}℃"
            } ?: "暂无数据",
            preference = buildPreference(preferenceTag)
        )

        val data = api.getAiAdvice(request).requireData()
        val advice = AiAdvice(
            cityId = bundle.city.cityId,
            preferenceTag = preferenceTag,
            dressing = data.dressing,
            travel = data.travel,
            sport = data.sport,
            summary = data.summary,
            modelName = data.modelName,
            isFallback = data.isFallback,
            updatedAt = System.currentTimeMillis()
        )

        cache.put(advice)
        advice
    }

    /**
     * 把 UI 的短标签扩展成更利于大模型理解的自然语言偏好。
     */
    private fun buildPreference(tag: String): String = when (tag.trim()) {
        "默认通用" -> "大学生日常通勤，偏好舒适百搭的穿搭"
        "怕冷星人" -> "大学生日常通勤，特别怕冷，需要重点保暖"
        "骑行通勤" -> "大学生骑行通勤，需要防风防雨，注意路面湿滑"
        "带娃出行" -> "家长带小朋友出行，需要关注温差、防晒与安全"
        else -> tag.ifBlank { "默认通用" }
    }
}
