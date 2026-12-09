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
 * 提供北京（晴）、上海（小雨）、成都（多云）、厦门（晴暖）与长沙（阴）等多态天气样本，
 * 便于在 B/C 分支合并前完整验证 8 种气象滤镜、24h 横向滚动曲线、实景瀑布流与 AI 建议。
 */
class MockCityRepository : CityRepository {

    private val defaultCities = listOf(
        City("101010100", "北京", "北京市", "北京", 39.90499, 116.40529, isDefault = true, sortOrder = 0),
        City("101020100", "上海", "上海市", "上海", 31.23037, 121.47370, isDefault = false, sortOrder = 1),
        City("101270101", "成都", "四川省", "成都", 30.57226, 104.06654, isDefault = false, sortOrder = 2),
        City("101230201", "厦门", "福建省", "厦门", 24.47983, 118.08942, isDefault = false, sortOrder = 3)
    )

    private val searchablePool = defaultCities + listOf(
        City("101250101", "长沙", "湖南省", "长沙", 28.22821, 112.93881),
        City("101280101", "广州", "广东省", "广州", 23.12911, 113.26438),
        City("101280601", "深圳", "广东省", "深圳", 22.54309, 114.05786),
        City("101210101", "杭州", "浙江省", "杭州", 30.27408, 120.15507),
        City("101200101", "武汉", "湖北省", "武汉", 30.59285, 114.30554),
        City("101110101", "西安", "陕西省", "西安", 34.34157, 108.93977),
        City("101050101", "哈尔滨", "黑龙江省", "哈尔滨", 45.80377, 126.53497)
    )

    private val savedCitiesFlow = MutableStateFlow(defaultCities)

    override fun observeSavedCities(): Flow<List<City>> = savedCitiesFlow

    override suspend fun searchCities(query: String): Result<List<City>> {
        delay(180)
        val trimmed = query.trim()
        val matched = if (trimmed.isEmpty()) searchablePool else searchablePool.filter {
            it.name.contains(trimmed, ignoreCase = true) ||
                it.adm1.contains(trimmed, ignoreCase = true) ||
                it.adm2.contains(trimmed, ignoreCase = true)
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
                temp = 6, feelsLike = 3, condition = WeatherCondition.OVERCAST, text = "多云转晴", icon = "104",
                windDir = "西北风", windScale = "3", humidity = 32, aqi = 38, aqiCat = "优", uvIndex = 3,
                alerts = listOf(
                    WeatherAlert(
                        title = "北京市气象台发布大风蓝色预警",
                        level = "蓝色",
                        typeName = "大风",
                        text = "预计今日午后至傍晚本市有4级左右偏北风，阵风可达7级，户外出行请注意防风保暖，远离高空悬挂物。"
                    )
                )
            ),
            "101020100" to createSampleBundle(
                city = City("101020100", "上海", "上海市", "上海", 31.23, 121.47, false, 1),
                temp = 13, feelsLike = 11, condition = WeatherCondition.RAINY, text = "小雨", icon = "305",
                windDir = "东南风", windScale = "4", humidity = 84, aqi = 52, aqiCat = "良", uvIndex = 1
            ),
            "101270101" to createSampleBundle(
                city = City("101270101", "成都", "四川省", "成都", 30.57, 104.06, false, 2),
                temp = 11, feelsLike = 10, condition = WeatherCondition.CLOUDY, text = "多云", icon = "101",
                windDir = "微风", windScale = "2", humidity = 65, aqi = 68, aqiCat = "良", uvIndex = 2
            ),
            "101230201" to createSampleBundle(
                city = City("101230201", "厦门", "福建省", "厦门", 24.48, 118.09, false, 3),
                temp = 20, feelsLike = 21, condition = WeatherCondition.SUNNY, text = "晴", icon = "100",
                windDir = "东风", windScale = "3", humidity = 54, aqi = 26, aqiCat = "优", uvIndex = 6
            ),
            "101050101" to createSampleBundle(
                city = City("101050101", "哈尔滨", "黑龙江省", "哈尔滨", 45.80, 126.53, false, 4),
                temp = -9, feelsLike = -15, condition = WeatherCondition.SNOWY, text = "小雪", icon = "400",
                windDir = "北风", windScale = "4", humidity = 72, aqi = 41, aqiCat = "优", uvIndex = 1
            )
        )
    )

    override fun observeWeather(cityId: String): Flow<WeatherBundle?> =
        weatherMap.map { map ->
            map[cityId] ?: createSampleBundle(
                city = City(cityId, "当前城市", "中国", "", 30.0, 114.0),
                temp = 15, feelsLike = 14, condition = WeatherCondition.SUNNY, text = "晴", icon = "100",
                windDir = "南风", windScale = "2", humidity = 48, aqi = 42, aqiCat = "优", uvIndex = 4
            )
        }

    override suspend fun refreshWeather(cityId: String, forceRefresh: Boolean): Result<Unit> {
        delay(500)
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
        windDir: String,
        windScale: String,
        humidity: Int,
        aqi: Int,
        aqiCat: String,
        uvIndex: Int,
        alerts: List<WeatherAlert> = emptyList()
    ): WeatherBundle {
        val hourly = listOf(
            HourlyForecast("2026-12-09T10:00+08:00", "现在", temp, icon, condition, text, humidity, if (condition == WeatherCondition.RAINY) 65 else 10),
            HourlyForecast("2026-12-09T11:00+08:00", "11:00", temp + 1, icon, condition, text, (humidity - 2).coerceIn(15, 98), if (condition == WeatherCondition.RAINY) 60 else 10),
            HourlyForecast("2026-12-09T12:00+08:00", "12:00", temp + 2, "101", WeatherCondition.CLOUDY, "多云", (humidity - 4).coerceIn(15, 98), 15),
            HourlyForecast("2026-12-09T13:00+08:00", "13:00", temp + 3, "100", WeatherCondition.SUNNY, "晴", (humidity - 6).coerceIn(15, 98), 5),
            HourlyForecast("2026-12-09T14:00+08:00", "14:00", temp + 3, "100", WeatherCondition.SUNNY, "晴", (humidity - 7).coerceIn(15, 98), 5),
            HourlyForecast("2026-12-09T15:00+08:00", "15:00", temp + 2, "101", WeatherCondition.CLOUDY, "多云", (humidity - 3).coerceIn(15, 98), 10),
            HourlyForecast("2026-12-09T16:00+08:00", "16:00", temp + 1, icon, condition, text, humidity, 20),
            HourlyForecast("2026-12-09T17:00+08:00", "17:00", temp - 1, "101", WeatherCondition.CLOUDY, "日落", (humidity + 4).coerceIn(15, 98), 15),
            HourlyForecast("2026-12-09T19:00+08:00", "19:00", temp - 3, "150", WeatherCondition.CLEAR_NIGHT, "晴", (humidity + 8).coerceIn(15, 98), 5),
            HourlyForecast("2026-12-09T21:00+08:00", "21:00", temp - 4, "150", WeatherCondition.CLEAR_NIGHT, "晴", (humidity + 11).coerceIn(15, 98), 5),
            HourlyForecast("2026-12-09T23:00+08:00", "23:00", temp - 5, "150", WeatherCondition.CLEAR_NIGHT, "晴", (humidity + 14).coerceIn(15, 98), 5),
            HourlyForecast("2026-12-10T02:00+08:00", "02:00", temp - 6, "150", WeatherCondition.CLEAR_NIGHT, "晴", (humidity + 16).coerceIn(15, 98), 5)
        )
        val daily = listOf(
            DailyForecast("12/09", "今天", temp + 3, temp - 6, icon, condition, text, "晴", humidity, "07:24", "16:52", uvIndex),
            DailyForecast("12/10", "明天", temp + 2, temp - 5, "101", WeatherCondition.CLOUDY, "多云", "多云", (humidity + 5).coerceAtMost(95), "07:25", "16:52", 2),
            DailyForecast("12/11", "周五", temp, temp - 7, "305", WeatherCondition.RAINY, "小雨", "阴", (humidity + 18).coerceAtMost(95), "07:26", "16:52", 1),
            DailyForecast("12/12", "周六", temp + 1, temp - 6, "100", WeatherCondition.SUNNY, "晴", "晴", (humidity - 5).coerceAtLeast(20), "07:27", "16:52", 4),
            DailyForecast("12/13", "周日", temp + 4, temp - 4, "100", WeatherCondition.SUNNY, "晴", "多云", (humidity - 8).coerceAtLeast(20), "07:27", "16:53", 4),
            DailyForecast("12/14", "周一", temp + 2, temp - 5, "101", WeatherCondition.CLOUDY, "多云", "阴", humidity, "07:28", "16:53", 2),
            DailyForecast("12/15", "周二", temp - 1, temp - 8, "400", WeatherCondition.SNOWY, "小雪", "多云", (humidity + 15).coerceAtMost(95), "07:29", "16:53", 1)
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
                windDir = windDir,
                windScale = windScale,
                humidity = humidity,
                precip = if (condition == WeatherCondition.RAINY) 1.6 else 0.0,
                pressure = 1024,
                vis = if (condition == WeatherCondition.RAINY) 12 else 20,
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
        if (username.isBlank() || password.length < 4) {
            return Result.failure(IllegalArgumentException("请输入有效用户名及至少4位密码"))
        }
        val user = UserInfo(1L, username.trim(), username.trim(), "mock-jwt-token")
        userFlow.value = user
        return Result.success(user)
    }

    override suspend fun register(username: String, password: String, nickname: String): Result<UserInfo> {
        delay(300)
        if (username.isBlank() || password.length < 4) {
            return Result.failure(IllegalArgumentException("用户名不能为空且密码不少于4位"))
        }
        val user = UserInfo(1L, username.trim(), nickname.ifBlank { username.trim() }, "mock-jwt-token")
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
                imageUrl = "https://picsum.photos/seed/sky_bj_1/600/820",
                description = "操场上空的冬日晴空，阳光超好但风有点凉！",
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
                cityId = "101010100",
                cityName = "北京",
                imageUrl = "https://picsum.photos/seed/sky_bj_2/600/660",
                description = "傍晚的晚霞层次太绝了，冷空气来了通透度拉满~",
                weatherTag = "多云",
                tempSnapshot = "4℃",
                authorId = 2L,
                authorNickname = "追风摄影师",
                likeCount = 25,
                isLiked = true,
                createdAt = System.currentTimeMillis() - 32 * 60 * 1000L
            ),
            LivePhoto(
                id = 103L,
                cityId = "101010100",
                cityName = "北京",
                imageUrl = "https://picsum.photos/seed/sky_bj_3/600/740",
                description = "早八人实拍，林荫道体感挺冷的记得戴围巾",
                weatherTag = "晴",
                tempSnapshot = "2℃",
                authorId = 3L,
                authorNickname = "晨光微露",
                likeCount = 6,
                isLiked = false,
                createdAt = System.currentTimeMillis() - 55 * 60 * 1000L
            ),
            LivePhoto(
                id = 104L,
                cityId = "101020100",
                cityName = "上海",
                imageUrl = "https://picsum.photos/seed/sky_sh_1/600/780",
                description = "外滩飘起细雨，路面反光很有氛围感，出门记得带伞！",
                weatherTag = "小雨",
                tempSnapshot = "13℃",
                authorId = 4L,
                authorNickname = "雨中漫步者",
                likeCount = 19,
                isLiked = false,
                createdAt = System.currentTimeMillis() - 25 * 60 * 1000L
            ),
            LivePhoto(
                id = 105L,
                cityId = "101270101",
                cityName = "成都",
                imageUrl = "https://picsum.photos/seed/sky_cd_1/600/720",
                description = "云层透出一点点温柔阳光，公园里散步很舒服",
                weatherTag = "多云",
                tempSnapshot = "11℃",
                authorId = 5L,
                authorNickname = "蓉城小茶",
                likeCount = 15,
                isLiked = false,
                createdAt = System.currentTimeMillis() - 40 * 60 * 1000L
            ),
            LivePhoto(
                id = 106L,
                cityId = "101230201",
                cityName = "厦门",
                imageUrl = "https://picsum.photos/seed/sky_xm_1/600/800",
                description = "环岛路蓝天大海20度，冬天穿卫衣太幸福了！",
                weatherTag = "晴",
                tempSnapshot = "20℃",
                authorId = 6L,
                authorNickname = "海风寄信",
                likeCount = 34,
                isLiked = true,
                createdAt = System.currentTimeMillis() - 12 * 60 * 1000L
            )
        )
    )

    override suspend fun getCityPhotos(cityId: String, page: Int, pageSize: Int): Result<List<LivePhoto>> {
        delay(220)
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
        delay(450)
        val newPhoto = LivePhoto(
            id = System.currentTimeMillis(),
            cityId = cityId,
            cityName = cityName,
            imageUrl = imageUri.toString(),
            description = description.ifBlank { "分享此刻${cityName}的实时天空~" },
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
    private val adviceMap = MutableStateFlow<Map<String, AiAdvice>>(
        mapOf(
            "101010100" to AiAdvice(
                cityId = "101010100",
                preferenceTag = "默认通用",
                dressing = "当前北京6℃、体感仅3℃且伴有3级西北风，建议穿加绒卫衣或针织衫搭配防风羽绒服，早晚零下注意戴好围巾与手套。",
                travel = "今日能见度极佳且无明显降水，适合步行或公共交通出行；骑行通勤迎风较冷，请注意做好面部与膝部防风。",
                sport = "空气质量为优（AQI 38），午后13:00~15:00气温回升至8℃左右，非常适合30分钟快走或户外慢跑，运动前请充分热身。",
                summary = "晴冷有风温差大，防风保暖别着凉！",
                modelName = "mock-llm-preview",
                isFallback = false,
                updatedAt = System.currentTimeMillis()
            )
        )
    )

    override fun observeCachedAdvice(cityId: String): Flow<AiAdvice?> =
        adviceMap.map { it[cityId] }

    override suspend fun generateAdvice(bundle: WeatherBundle, preferenceTag: String): Result<AiAdvice> {
        delay(550)
        val now = bundle.now
        val temp = now?.temp ?: 12
        val feels = now?.feelsLike ?: temp
        val text = now?.text ?: "晴"
        val cityName = bundle.city.name
        val wind = "${now?.windDir ?: "微风"}${now?.windScale ?: "2"}级"

        val prefTip = when {
            preferenceTag == "怕冷星人" -> "考虑到您偏怕冷，建议比常规多添一层保暖内搭并随身带暖手宝。"
            preferenceTag == "骑行通勤" -> "骑行风寒效应明显，务必佩戴防风手套、护耳和挡风外层。"
            preferenceTag == "户外运动" -> "建议采用速干内层 + 轻便防风夹克，运动后及时擦汗换衣避免受凉。"
            preferenceTag == "亲子出行" -> "带孩子外出建议选择洋葱式穿法方便穿脱，并准备温水与防风帽。"
            preferenceTag == "默认通用" -> "整体温差变化明显，早晚外出注意适时添减衣物。"
            else -> "针对您提到的「$preferenceTag」场景，建议兼顾保暖与行动便利，采用易穿脱的分层穿搭，并提前备好防风/遮阳配件。"
        }

        val advice = AiAdvice(
            cityId = bundle.city.cityId,
            preferenceTag = preferenceTag,
            dressing = "${cityName}当前${temp}℃（体感${feels}℃），$wind。$prefTip",
            travel = if (text.contains("雨") || text.contains("雪")) {
                "当前有$text，路面湿滑能见度略降，出行请务必携带雨具、穿防滑鞋并预留15分钟通勤余量。"
            } else {
                "今日${text}、能见度良好，整体交通顺畅，适合步行、骑行或公共交通出行。"
            },
            sport = if ((now?.aqi ?: 50) <= 100 && !text.contains("雨")) {
                "空气质量${now?.aqiCategory ?: "良"}，推荐午后气温最高时段进行户外慢跑或拉伸运动。"
            } else {
                "受天气或湿度影响，今日更推荐在室内健身房进行有氧或力量训练。"
            },
            summary = if (text.contains("雨")) "${cityName}${text}湿滑，带伞慢行更安心" else "${cityName}${text}${temp}℃，$preferenceTag 暖心出行！",
            modelName = "mock-llm-preview",
            isFallback = false,
            updatedAt = System.currentTimeMillis()
        )
        adviceMap.update { it + (bundle.city.cityId to advice) }
        return Result.success(advice)
    }
}
