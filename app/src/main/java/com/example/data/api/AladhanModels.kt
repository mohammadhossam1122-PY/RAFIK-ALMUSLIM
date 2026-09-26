package com.example.data.api

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AladhanResponse(
    @Json(name = "code") val code: Int? = null,
    @Json(name = "status") val status: String? = null,
    @Json(name = "data") val data: AladhanData? = null
)

@JsonClass(generateAdapter = true)
data class AladhanData(
    @Json(name = "timings") val timings: TimingsResponse? = null,
    @Json(name = "date") val date: DateResponse? = null,
    @Json(name = "meta") val meta: MetaResponse? = null
)

@JsonClass(generateAdapter = true)
data class TimingsResponse(
    @Json(name = "Fajr") val fajr: String? = null,
    @Json(name = "Sunrise") val sunrise: String? = null,
    @Json(name = "Dhuhr") val dhuhr: String? = null,
    @Json(name = "Asr") val asr: String? = null,
    @Json(name = "Sunset") val sunset: String? = null,
    @Json(name = "Maghrib") val maghrib: String? = null,
    @Json(name = "Isha") val isha: String? = null,
    @Json(name = "Imsak") val imsak: String? = null,
    @Json(name = "Midnight") val midnight: String? = null
)

@JsonClass(generateAdapter = true)
data class DateResponse(
    @Json(name = "readable") val readable: String? = null,
    @Json(name = "timestamp") val timestamp: String? = null,
    @Json(name = "hijri") val hijri: HijriResponse? = null,
    @Json(name = "gregorian") val gregorian: GregorianResponse? = null
)

@JsonClass(generateAdapter = true)
data class HijriResponse(
    @Json(name = "date") val date: String? = null,
    @Json(name = "format") val format: String? = null,
    @Json(name = "day") val day: String? = null,
    @Json(name = "weekday") val weekday: HijriWeekday? = null,
    @Json(name = "month") val month: HijriMonth? = null,
    @Json(name = "year") val year: String? = null
)

@JsonClass(generateAdapter = true)
data class HijriWeekday(
    @Json(name = "en") val en: String? = null,
    @Json(name = "ar") val ar: String? = null
)

@JsonClass(generateAdapter = true)
data class HijriMonth(
    @Json(name = "number") val number: Int? = null,
    @Json(name = "en") val en: String? = null,
    @Json(name = "ar") val ar: String? = null
)

@JsonClass(generateAdapter = true)
data class GregorianResponse(
    @Json(name = "date") val date: String? = null,
    @Json(name = "day") val day: String? = null,
    @Json(name = "month") val month: GregorianMonth? = null,
    @Json(name = "year") val year: String? = null
)

@JsonClass(generateAdapter = true)
data class GregorianMonth(
    @Json(name = "number") val number: Int? = null,
    @Json(name = "en") val en: String? = null
)

@JsonClass(generateAdapter = true)
data class MetaResponse(
    @Json(name = "latitude") val latitude: Double? = null,
    @Json(name = "longitude") val longitude: Double? = null,
    @Json(name = "timezone") val timezone: String? = null,
    @Json(name = "method") val method: MethodResponse? = null
)

@JsonClass(generateAdapter = true)
data class MethodResponse(
    @Json(name = "id") val id: Int? = null,
    @Json(name = "name") val name: String? = null
)
