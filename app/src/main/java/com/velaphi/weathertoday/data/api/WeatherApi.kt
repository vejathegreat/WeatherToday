package com.velaphi.weathertoday.data.api

import com.velaphi.weathertoday.data.model.CityResponse
import com.velaphi.weathertoday.data.model.ForecastResponse
import com.velaphi.weathertoday.data.model.WeatherResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface WeatherApi {
    @GET("data/2.5/weather")
    suspend fun getCurrentWeather(
        @Query("lat") latitude: Double,
        @Query("lon") longitude: Double,
        @Query("appid") apiKey: String,
        @Query("units") units: String = "metric"
    ): WeatherResponse

    /** Five days of forecasts in three-hour steps. */
    @GET("data/2.5/forecast")
    suspend fun getForecast(
        @Query("lat") latitude: Double,
        @Query("lon") longitude: Double,
        @Query("appid") apiKey: String,
        @Query("units") units: String = "metric"
    ): ForecastResponse

    @GET("geo/1.0/direct")
    suspend fun searchCities(
        @Query("q") query: String,
        @Query("appid") apiKey: String,
        @Query("limit") limit: Int = 5
    ): List<CityResponse>
}
