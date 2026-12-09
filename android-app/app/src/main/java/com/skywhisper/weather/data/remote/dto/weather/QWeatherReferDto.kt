package com.skywhisper.weather.data.remote.dto.weather

import com.google.gson.annotations.SerializedName

/**
 * 和风接口共用的数据来源与许可信息。
 *
 * @property sources 原始数据来源或来源说明。
 * @property license 数据许可或版权说明。
 */
data class QWeatherReferDto(
    @field:SerializedName("sources") val sources: List<String?>? = null,
    @field:SerializedName("license") val license: List<String?>? = null
)
