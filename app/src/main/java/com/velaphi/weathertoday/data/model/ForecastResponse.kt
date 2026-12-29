package com.velaphi.weathertoday.data.model

import com.google.gson.annotations.SerializedName

data class ForecastResponse(
    @SerializedName("list") val entries: List<ForecastEntry>
)

data class ForecastEntry(
    @SerializedName("dt") val dt: Long,
    @SerializedName("main") val main: Main,
    @SerializedName("weather") val weather: List<Weather>,
    @SerializedName("pop") val rainProbability: Double
)

data class CityResponse(
    @SerializedName("name") val name: String,
    @SerializedName("state") val state: String?,
    @SerializedName("country") val country: String,
    @SerializedName("lat") val latitude: Double,
    @SerializedName("lon") val longitude: Double
)
