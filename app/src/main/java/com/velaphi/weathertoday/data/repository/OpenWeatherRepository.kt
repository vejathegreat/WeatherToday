package com.velaphi.weathertoday.data.repository

import com.google.gson.JsonParseException
import com.velaphi.weathertoday.data.api.WeatherApi
import com.velaphi.weathertoday.data.mapper.toCity
import com.velaphi.weathertoday.data.mapper.toReport
import com.velaphi.weathertoday.domain.model.City
import com.velaphi.weathertoday.domain.model.Coordinates
import com.velaphi.weathertoday.domain.model.WeatherError
import com.velaphi.weathertoday.domain.model.WeatherException
import com.velaphi.weathertoday.domain.model.WeatherReport
import com.velaphi.weathertoday.domain.repository.WeatherRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import retrofit2.HttpException
import java.io.IOException

class OpenWeatherRepository(
    private val api: WeatherApi,
    private val apiKey: String,
    private val now: () -> Long = { System.currentTimeMillis() / 1000 }
) : WeatherRepository {

    override suspend fun getWeather(coordinates: Coordinates, city: City?): WeatherReport = request {
        coroutineScope {
            val (latitude, longitude) = coordinates
            val current = async { api.getCurrentWeather(latitude, longitude, apiKey) }
            val forecast = async { api.getForecast(latitude, longitude, apiKey) }
            current.await().toReport(forecast.await(), city, fetchedAt = now())
        }
    }

    override suspend fun searchCities(query: String): List<City> = request {
        api.searchCities(query, apiKey)
            .map { it.toCity() }
            .distinctBy { Triple(it.name, it.region, it.country) }
    }

    private suspend fun <T> request(block: suspend () -> T): T {
        if (apiKey.isBlank()) throw WeatherException(WeatherError.InvalidApiKey)
        return try {
            block()
        } catch (e: HttpException) {
            val error = if (e.code() == 401) WeatherError.InvalidApiKey else WeatherError.Service
            throw WeatherException(error, e)
        } catch (e: JsonParseException) {
            throw WeatherException(WeatherError.Service, e)
        } catch (e: IOException) {
            throw WeatherException(WeatherError.Offline, e)
        }
    }
}
