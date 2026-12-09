package com.skywhisper.weather.data.mock

import android.net.Uri
import com.skywhisper.weather.data.repository.AiAdviceRepository
import com.skywhisper.weather.data.repository.AuthRepository
import com.skywhisper.weather.data.repository.CityRepository
import com.skywhisper.weather.data.repository.PhotoRepository
import com.skywhisper.weather.data.repository.WeatherRepository
import com.skywhisper.weather.model.AiAdvice
import com.skywhisper.weather.model.City
import com.skywhisper.weather.model.DailyForecast
import com.skywhisper.weather.model.HourlyForecast
import com.skywhisper.weather.model.LivePhoto
import com.skywhisper.weather.model.UserInfo
import com.skywhisper.weather.model.WeatherAlert
import com.skywhisper.weather.model.WeatherBundle
import com.skywhisper.weather.model.WeatherCondition
import com.skywhisper.weather.model.WeatherNow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * 前端独立开发与 UI 预览用 Mock 仓库实现集合（负责人：成员 A）。
 * 在成员 B 与成员 C 的真实 Impl 合并前，AppContainer 默认注入本文件中的 Mock 实现。
 */
class MockCityRepository : CityRepository {

    private val defaultCities = listOf(
        City("101010100", "北京", "北京市", "北京", 39.90499, 116.40529, isDefault = true, sortOrder = 0),
        City("101020100", "上海", "上海市", "上海", 31.23037, 121.47370, isDefault = false, sortOrder = 1),
        City("101270101", "成都", "四川省", "成都", 30.57226, 104.06654, isDefault = false, sortOrder = 2)
    )

    private val searchablePool = defaultCities + listOf(
        City("101280101", "广州", "广东省", "广州", 23.12911, 113.26438),
        City("101280601", "深圳", "广东省", "深圳", 22.54309, 114.05786),
        City("101210101", "杭州", "浙江省", "杭州", 30.27408, 120.15507),
        City("101200101", "武汉", "湖北省", "武汉", 30.59285, 114.30554),
        City("101110101", "西安", "陕西省", "西安", 34.34157, 108.93977)
    )

    private val savedCitiesFlow = MutableStateFlow(defaultCities)

    override fun observeSavedCities(): Flow<List<City>> = savedCitiesFlow

    override suspend fun searchCities(query: String): Result<List<City>> {
        delay(200)
        val trimmed = query.trim()
        val matched = if (trimmed.isEmpty()) searchablePool else searchablePool.filter {
            it.name.contains(trimmed, ignoreCase = true) || it.adm1.contains(trimmed, ignoreCase = true)
        }
        return Result.success(matched)
    }

    override suspend fun addCity(city: City) {
        savedCitiesFlow.update { current ->
            if (current.any { it.cityId == city.cityId }) current
            else current + city.copy(isDefault = current.isEmpty(), sortOrder = current.size)
        }
    }

    override suspend fun deleteCity(cityId: String) {
        savedCitiesFlow.update { current ->
            val filtered = current.filterNot { it.cityId == cityId }
            if (filtered.isNotEmpty() && filtered.none { it.isDefault }) {
                filtered.mapIndexed { idx, c -> c.copy(isDefault = idx == 0, sortOrder = idx) }
            } else {
                filtered.mapIndexed { idx, c -> c.copy(sortOrder = idx) }
            }
        }
    }

    override suspend fun setDefaultCity(cityId: String) {
        savedCitiesFlow.update { current ->
            current.map { it.copy(isDefault = it.cityId == cityId) }
        }
    }
}

class MockWeatherRepository(
    private val cityRepository: CityRepository
) : WeatherRepository {

    private val nowMs get() = System.currentTimeMillis()

    private val weatherMap = MutableStateFlow(
        mapOf(
            "101010100" to createSampleBundle(
                city = City("101010100", "北京", "北京市", "北京", 39.90, 116.40, true, 0),
                temp = 6, feelsLike = 3, condition = WeatherCondition.SUNNY, text = "晴", icon = "100",
                humidity = 32, aqi = 38, aqiCat = "优",
                alerts = listOf(WeatherAlert("北京市气象台发布大风蓝色预警", "蓝色", "大风", "预计今日午后至傍晚有4级左右偏北风，阵风可达7级，请注意防风保暖。"))
            ),
            "101020100" to createSampleBundle(
                city = City("101020100", "上海", "上海市", "上海", 31.23, 121.47, false, 1),
                temp = 13, feelsLike = 12, condition = WeatherCondition.RAINY, text = "小雨", icon = "305",
                humidity = 78, aqi = 52, aqiCat = "良"
            ),
            "101270101" to createSampleBundle(
                city = City("101270101", "成都", "四川省", "成都", 30.57, 104.06, false, 2),
                temp = 11, feelsLike = 10, condition = WeatherCondition.CLOUDY, text = "多云", icon = "101",
                humidity = 65, aqi = 68, aqiCat = "良"
            )
        )
    )

    override fun observeWeather(cityId: String): Flow<WeatherBundle?> =
        weatherMap.map { map ->
            map[cityId] ?: createSampleBundle(
                city = City(cityId, "城市$cityId", "中国", "", 30.0, 114.0),
                temp = 15, feelsLike = 14, condition = WeatherCondition.CLOUDY, text = "多云", icon = "101",
                humidity = 50, aqi = 45, aqiCat = "优"
            )
        }

    override suspend fun refreshWeather(cityId: String, forceRefresh: Boolean): Result<Unit> {
        delay(450)
        weatherMap.update { current ->
            val old = current[cityId] ?: return@update current
            current + (cityId to old.copy(now = old.now?.copy(updatedAt = nowMs)))
        }
        return Result.success(Unit)
    }

    private fun createSampleBundle(
        city: City,
        temp: Int,
        feelsLike: Int,
        condition: WeatherCondition,
        text: String,
        icon: String,
        humidity: Int,
        aqi: Int,
        aqiCat: String,
        alerts: List<WeatherAlert> = emptyList()
    ): WeatherBundle {
        val hourly = listOf(
            HourlyForecast("2026-12-09T10:00+08:00", "现在", temp, icon, condition, text, humidity, 10),
            HourlyForecast("2026-12-09T12:00+08:00", "12时", temp + 2, icon, condition, text, humidity - 4, 5),
            HourlyForecast("2026-12-09T14:00+08:00", "14时", temp + 3, icon, condition, text, humidity - 6, 5),
            HourlyForecast("2026-12-09T16:00+08:00", "16时", temp + 1, "101", WeatherCondition.CLOUDY, "多云", humidity, 15),
            HourlyForecast("2026-12-09T18:00+08:00", "18时", temp - 2, "150", WeatherCondition.CLEAR_NIGHT, "晴", humidity + 8, 10),
            HourlyForecast("2026-12-09T20:00+08:00", "20时", temp - 4, "150", WeatherCondition.CLEAR_NIGHT, "晴", humidity + 12, 5),
            HourlyForecast("2026-12-09T22:00+08:00", "22时", temp - 5, "150", WeatherCondition.CLEAR_NIGHT, "晴", humidity + 15, 5),
            HourlyForecast("2026-12-10T00:00+08:00", "00时", temp - 6, "150", WeatherCondition.CLEAR_NIGHT, "晴", humidity + 18, 5)
        )
        val daily = listOf(
            DailyForecast("2026-12-09", "今天", temp + 3, temp - 6, icon, condition, text, "晴", humidity, "07:24", "16:49", 3),
            DailyForecast("2026-12-10", "明天", temp + 2, temp - 5, "101", WeatherCondition.CLOUDY, "多云", "多云", humidity + 5, "07:25", "16:49", 2),
            DailyForecast("2026-12-11", "周五", temp, temp - 7, "305", WeatherCondition.RAINY, "小雨", "阴", humidity + 18, "07:26", "16:49", 1),
            DailyForecast("2026-12-12", "周六", temp + 1, temp - 6, "100", WeatherCondition.SUNNY, "晴", "晴", humidity - 5, "07:27", "16:49", 3),
            DailyForecast("2026-12-13", "周日", temp + 4, temp - 4, "100", WeatherCondition.SUNNY, "晴", "多云", humidity - 8, "07:27", "16:50", 4),
            DailyForecast("2026-12-14", "周一", temp + 2, temp - 5, "101", WeatherCondition.CLOUDY, "多云", "阴", humidity, "07:28", "16:50", 2),
            DailyForecast("2026-12-15", "周二", temp - 1, temp - 8, "400", WeatherCondition.SNOWY, "小雪", "多云", humidity + 20, "07:29", "16:50", 1)
        )
        return WeatherBundle(
            city = city,
            now = WeatherNow(
                cityId = city.cityId,
                temp = temp,
                feelsLike = feelsLike,
                iconCode = icon,
                condition = condition,
                text = text,
                windDir = "西北风",
                windScale = "3",
                humidity = humidity,
                precip = if (condition == WeatherCondition.RAINY) 1.2 else 0.0,
                pressure = 1024,
                vis = 20,
                aqi = aqi,
                aqiCategory = aqiCat,
                obsTime = "2026-12-09T10:00+08:00",
                updatedAt = nowMs
            ),
            hourly = hourly,
            daily = daily,
            alerts = alerts
        )
    }
}

class MockAuthRepository : AuthRepository {
    private val userFlow = MutableStateFlow<UserInfo?>(
        UserInfo(1L, "demo_user", "晴语体验官", "mock-jwt-token")
    )

    override fun observeCurrentUser(): Flow<UserInfo?> = userFlow

    override suspend fun login(username: String, password: String): Result<UserInfo> {
        delay(300)
        val user = UserInfo(1L, username, username, "mock-jwt-token")
        userFlow.value = user
        return Result.success(user)
    }

    override suspend fun register(username: String, password: String, nickname: String): Result<UserInfo> {
        delay(300)
        val user = UserInfo(1L, username, nickname.ifBlank { username }, "mock-jwt-token")
        userFlow.value = user
        return Result.success(user)
    }

    override suspend fun logout() {
        userFlow.value = null
    }
}

class MockPhotoRepository : PhotoRepository {
    private val photosFlow = MutableStateFlow(
        listOf(
            LivePhoto(
                id = 101L,
                cityId = "101010100",
                cityName = "北京",
                imageUrl = "https://picsum.photos/seed/beijing_sky/600/800",
                description = "校园操场上空的冬日晴空，阳光很好但风有点凉！",
                weatherTag = "晴",
                tempSnapshot = "6℃",
                authorId = 1L,
                authorNickname = "晴语体验官",
                likeCount = 12,
                isLiked = false,
                createdAt = System.currentTimeMillis() - 18 * 60 * 1000L
            ),
            LivePhoto(
                id = 102L,
                cityId = "101020100",
                cityName = "上海",
                imageUrl = "https://picsum.photos/seed/shanghai_rain/600/720",
                description = "外滩飘起细雨，出门记得带伞~",
                weatherTag = "小雨",
                tempSnapshot = "13℃",
                authorId = 2L,
                authorNickname = "云端漫步",
                likeCount = 8,
                isLiked = true,
                createdAt = System.currentTimeMillis() - 45 * 60 * 1000L
            )
        )
    )

    override suspend fun getCityPhotos(cityId: String, page: Int, pageSize: Int): Result<List<LivePhoto>> {
        delay(250)
        val filtered = photosFlow.value.filter { it.cityId == cityId }
        return Result.success(filtered.ifEmpty { photosFlow.value })
    }

    override suspend fun uploadPhoto(
        imageUri: Uri,
        cityId: String,
        cityName: String,
        description: String,
        weatherTag: String,
        tempSnapshot: String
    ): Result<LivePhoto> {
        delay(500)
        val newPhoto = LivePhoto(
            id = System.currentTimeMillis(),
            cityId = cityId,
            cityName = cityName,
            imageUrl = imageUri.toString(),
            description = description,
            weatherTag = weatherTag,
            tempSnapshot = tempSnapshot,
            authorId = 1L,
            authorNickname = "晴语体验官",
            likeCount = 0,
            isLiked = false,
            createdAt = System.currentTimeMillis()
        )
        photosFlow.update { listOf(newPhoto) + it }
        return Result.success(newPhoto)
    }

    override suspend fun toggleLike(photoId: Long): Result<Pair<Boolean, Int>> {
        var result = false to 0
        photosFlow.update { list ->
            list.map { item ->
                if (item.id == photoId) {
                    val nextLiked = !item.isLiked
                    val nextCount = (item.likeCount + if (nextLiked) 1 else -1).coerceAtLeast(0)
                    result = nextLiked to nextCount
                    item.copy(isLiked = nextLiked, likeCount = nextCount)
                } else item
            }
        }
        return Result.success(result)
    }

    override suspend fun deletePhoto(photoId: Long): Result<Unit> {
        photosFlow.update { list -> list.filterNot { it.id == photoId } }
        return Result.success(Unit)
    }
}

class MockAiAdviceRepository : AiAdviceRepository {
    private val adviceMap = MutableStateFlow<Map<String, AiAdvice>>(emptyMap())

    override fun observeCachedAdvice(cityId: String): Flow<AiAdvice?> =
        adviceMap.map { it[cityId] }

    override suspend fun generateAdvice(bundle: WeatherBundle, preferenceTag: String): Result<AiAdvice> {
        delay(600)
        val temp = bundle.now?.temp ?: 12
        val text = bundle.now?.text ?: "晴"
        val advice = AiAdvice(
            cityId = bundle.city.cityId,
            preferenceTag = preferenceTag,
            dressing = "${bundle.city.name}当前${temp}℃（$text），结合您的“$preferenceTag”偏好，建议采用洋葱式分层穿搭，外搭防风保暖外套，早晚注意颈部保暖。",
            travel = "今日能见度良好，${if (text.contains("雨")) "路面湿滑请务必携带雨具并预留通勤时间" else "适合步行或公共交通出行，骑行注意防风"}。",
            sport = "推荐在午后气温相对温和时段进行30分钟快走或慢跑，运动前充分热身，避免迎风受凉。",
            summary = "${bundle.city.name}$text ${temp}℃，防风保暖好心情！",
            modelName = "mock-llm-preview",
            isFallback = false,
            updatedAt = System.currentTimeMillis()
        )
        adviceMap.update { it + (bundle.city.cityId to advice) }
        return Result.success(advice)
    }
}
