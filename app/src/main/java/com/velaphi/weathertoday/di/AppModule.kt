package com.velaphi.weathertoday.di

import com.google.gson.Gson
import com.velaphi.weathertoday.BuildConfig
import com.velaphi.weathertoday.data.api.WeatherApi
import com.velaphi.weathertoday.data.local.DataStoreWeatherStore
import com.velaphi.weathertoday.data.location.FusedLocationProvider
import com.velaphi.weathertoday.data.repository.OpenWeatherRepository
import com.velaphi.weathertoday.domain.repository.LocationProvider
import com.velaphi.weathertoday.domain.repository.WeatherRepository
import com.velaphi.weathertoday.domain.repository.WeatherStore
import com.velaphi.weathertoday.domain.usecase.GetWeatherUseCase
import com.velaphi.weathertoday.presentation.WeatherViewModel
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

private const val BASE_URL = "https://api.openweathermap.org/"

val appModule = module {
    single { Gson() }
    single {
        OkHttpClient.Builder()
            .apply {
                // Request URLs contain the API key, so never log them in release builds.
                if (BuildConfig.DEBUG) {
                    addInterceptor(
                        HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC)
                    )
                }
            }
            .build()
    }
    single<WeatherApi> {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(get())
            .addConverterFactory(GsonConverterFactory.create(get()))
            .build()
            .create(WeatherApi::class.java)
    }

    single<WeatherRepository> { OpenWeatherRepository(get(), BuildConfig.WEATHER_API_KEY) }
    single<WeatherStore> { DataStoreWeatherStore(androidContext(), get()) }
    single<LocationProvider> { FusedLocationProvider(androidContext()) }

    factory { GetWeatherUseCase(get(), get(), get()) }
    viewModel { WeatherViewModel(get(), get(), get(), get()) }
}
