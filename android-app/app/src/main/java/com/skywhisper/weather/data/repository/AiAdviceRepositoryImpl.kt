package com.skywhisper.weather.data.repository

import android.content.Context
import com.google.gson.Gson
import com.skywhisper.weather.data.local.dao.AiAdviceDao
import com.skywhisper.weather.data.local.mapper.toDomain
import com.skywhisper.weather.data.local.mapper.toEntity
import com.skywhisper.weather.data.remote.BackendApiService
import com.skywhisper.weather.data.remote.dto.backend.AiAdviceRequestDto
import com.skywhisper.weather.data.remote.dto.backend.requireData
import com.skywhisper.weather.data.remote.dto.backend.runBackendCall
import com.skywhisper.weather.model.AiAdvice
import com.skywhisper.weather.model.WeatherBundle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * AI 生活建议本地缓存抽象。
 *
 * 提供两种实现：
 * - [RoomAiAdviceCache]：联调主路径，复用成员 B 的 Room AiAdviceDao；
 * - [PrefsAiAdviceCache]：轻量兜底，便于脱离 Room 单独调试。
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
 * 基于 Room AiAdviceDao 的缓存实现（与成员 B 的本地数据库联调主路径）。
 *
 * 复用 B 已实现的 AiAdviceCacheEntity 与 LocalMappers：
 * - 读取时把 Entity 转回领域模型，并恢复 isFallback 标记；
 * - 写入时把领域模型转为 Entity，保证与 Room 表结构一致。
 */
class RoomAiAdviceCache(private val adviceDao: AiAdviceDao) : AiAdviceCache {

    override fun observe(cityId: String): Flow<AiAdvice?> =
        adviceDao.observeByCityId(cityId).map { entity -> entity?.toDomain() }

    override suspend fun put(advice: AiAdvice) {
        adviceDao.upsert(advice.toEntity())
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
     * 本次进程内最近生成的建议。
     *
     * 作用：即使 Room 缓存写入失败（例如 Mock 预览模式下城市尚未写入 saved_cities），
     * 也能让 A 的 AI 页面通过 observeCachedAdvice 立即拿到刚生成的结果，避免一直转圈。
     */
    private val latestGeneratedAdvice = MutableStateFlow<Map<String, AiAdvice>>(emptyMap())

    /**
     * 联调构造器：直接传入成员 B 的 Room DAO，与 AppContainer 的 TODO 完全一致。
     */
    constructor(api: BackendApiService, adviceDao: AiAdviceDao) : this(
        api = api,
        cache = RoomAiAdviceCache(adviceDao)
    )

    /**
     * 便捷构造器：成员 A 在 AppContainer 中可直接传入 applicationContext，
     * 无需手动创建缓存对象（适用于未接入 Room 的独立调试）。
     */
    constructor(api: BackendApiService, context: Context) : this(
        api = api,
        cache = PrefsAiAdviceCache(context)
    )

    override fun observeCachedAdvice(cityId: String): Flow<AiAdvice?> =
        combine(
            cache.observe(cityId),
            latestGeneratedAdvice.map { cacheMap -> cacheMap[cityId] }
        ) { persisted, inMemory ->
            // 仅当本次进程新生成的建议不晚于持久层缓存时优先返回，避免冷启动初始 null 覆盖 Room 历史记录
            when {
                inMemory == null -> persisted
                persisted == null -> inMemory
                inMemory.updatedAt >= persisted.updatedAt -> inMemory
                else -> persisted
            }
        }.distinctUntilChanged()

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

        // 先更新进程内流，确保 UI 立即拿到结果；再尝试持久化到 Room/Preferences
        latestGeneratedAdvice.update { cacheMap -> cacheMap + (advice.cityId to advice) }

        try {
            cache.put(advice)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // 缓存失败（如 Mock 预览模式下城市尚未写入 Room）不应阻断本次建议展示
        }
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
