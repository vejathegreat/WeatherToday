# 🌤️ Weather Today

**Weather Today** is an Android weather app built with **Jetpack Compose**. It shows the current weather and forecast for where you are, or for any city you search for.

| Clear | Snow | Rain | Night |
|---|---|---|---|
| <img src="docs/screenshots/cape-town.png" width="200" alt="Clear sky in Cape Town"> | <img src="docs/screenshots/quebec.png" width="200" alt="Snow in Quebec"> | <img src="docs/screenshots/quito.png" width="200" alt="Light rain in Quito"> | <img src="docs/screenshots/tokyo.png" width="200" alt="Clear night in Tokyo"> |

| Fog | Clouds | Details | Search |
|---|---|---|---|
| <img src="docs/screenshots/yakutsk.png" width="200" alt="Fog in Yakutsk"> | <img src="docs/screenshots/kinshasa.png" width="200" alt="Scattered clouds in Kinshasa"> | <img src="docs/screenshots/cape-town-details.png" width="200" alt="Forecast, daylight and details"> | <img src="docs/screenshots/search.png" width="200" alt="City search"> |

## ✨ Features

- 📍 Weather for your location or a city you search for
- 🕒 Forecast for the next 24 hours and 5 days
- 📴 The last weather stays available offline, labelled with its time
- 🌡️ °C / °F, remembered between launches
- 🌅 Sunrise, sunset, wind, humidity, visibility and pressure
- 🎨 A sky that follows the weather and the time of day
- 🔄 Pull to refresh

## ⚙️ Setup

1. **Clone the repository**:
   ```bash
   git clone https://github.com/vejathegreat/WeatherToday.git
   ```

2. **Add your [OpenWeatherMap API key](https://home.openweathermap.org/api_keys)** to `local.properties` in the root of the project:
   ```properties
   weatherApiKey=your_api_key_here
   ```
   The app builds without a key, but shows a message instead of weather. A new key can take a while to become active.

3. **Build and run** the project in Android Studio.

## 🏛️ Architecture

The app uses **MVI** (Model–View–Intent), with **Koin** for dependency injection:

```
            WeatherIntent                 WeatherChange
WeatherScreen ─────────▶ WeatherViewModel ─────────▶ reduce()
      ▲                        │                         │
      │                        └──▶ WeatherEffect        │
      └───────────────── WeatherUiState ◀────────────────┘
```

- `WeatherUiState` is everything the screen shows, in one immutable object.
- `WeatherIntent` is what the user did. `onIntent()` is the only way into the ViewModel.
- `reduce()` is a pure function, and the only place that creates a new state.
- `WeatherEffect` is for things that happen once, such as the permission dialog.

```
com.velaphi.weathertoday/
├── data/
│   ├── api/          # Retrofit interface
│   ├── local/        # Saved city, unit and weather (DataStore)
│   ├── location/     # Device location
│   ├── mapper/       # API responses → domain models
│   ├── model/        # API responses
│   └── repository/
├── di/               # Koin module
├── domain/           # Models, interfaces and use case
├── presentation/     # MVI contract, reducer and ViewModel
└── ui/               # Compose screens and theme
```

## 🛠️ Libraries

Jetpack Compose with Material 3, Koin, Kotlin Coroutines and Flow, Retrofit, OkHttp, Gson, DataStore and Google Play Services Location. Tests use JUnit, MockK, Turbine and Compose UI Test. Versions are in [`libs.versions.toml`](gradle/libs.versions.toml).

## 🧪 Tests

```bash
./gradlew testDebugUnitTest          # unit tests
./gradlew connectedDebugAndroidTest  # UI tests, on a device or emulator
```

## 🔐 Permissions

- `INTERNET` to load the weather
- `ACCESS_COARSE_LOCATION` and `ACCESS_FINE_LOCATION` for the weather where you are. Approximate location is enough, and searching for a city needs neither.

## 🌍 API

Data comes from [OpenWeatherMap](https://openweathermap.org/api): `/data/2.5/weather`, `/data/2.5/forecast` and `/geo/1.0/direct`.

## 🤝 Contributing

Contributions are welcome! Feel free to [open an issue](https://github.com/vejathegreat/WeatherToday/issues) or submit a pull request.

## 📄 License

This project is licensed under the MIT License.
