package com.velaphi.weathertoday.data.local

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.velaphi.weathertoday.domain.model.City
import com.velaphi.weathertoday.domain.model.TemperatureUnit
import com.velaphi.weathertoday.domain.model.WeatherReport
import com.velaphi.weathertoday.domain.repository.SavedWeather
import com.velaphi.weathertoday.domain.repository.WeatherStore
import kotlinx.coroutines.flow.first

private val Context.weatherDataStore by preferencesDataStore(
    name = "weather",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

class DataStoreWeatherStore(context: Context, private val gson: Gson) : WeatherStore {

    private val dataStore = context.weatherDataStore

    override suspend fun read(): SavedWeather {
        val preferences = dataStore.data.first()
        return SavedWeather(
            city = preferences.decode(CITY),
            unit = TemperatureUnit.entries.find { it.name == preferences[UNIT] }
                ?: TemperatureUnit.Celsius,
            report = preferences.decode(REPORT)
        )
    }

    override suspend fun saveCity(city: City?) {
        dataStore.edit { if (city == null) it.remove(CITY) else it[CITY] = gson.toJson(city) }
    }

    override suspend fun saveUnit(unit: TemperatureUnit) {
        dataStore.edit { it[UNIT] = unit.name }
    }

    override suspend fun saveReport(report: WeatherReport) {
        dataStore.edit { it[REPORT] = gson.toJson(report) }
    }

    private inline fun <reified T> Preferences.decode(key: Preferences.Key<String>): T? = try {
        this[key]?.let { gson.fromJson(it, T::class.java) }
    } catch (e: JsonParseException) {
        null
    }

    private companion object {
        val CITY = stringPreferencesKey("city")
        val UNIT = stringPreferencesKey("unit")
        val REPORT = stringPreferencesKey("report")
    }
}
