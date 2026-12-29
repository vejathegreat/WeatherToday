# 🌤️ Weather Today

**Weather Today** is an Android weather app drawn as a paper landscape, built with **Jetpack Compose**. The ridge of the hills *is* the temperature over the next 24 hours, so the picture is also the forecast.

| Sunrise | Clear day | Looking ahead | Days and readings |
|---|---|---|---|
| <img src="docs/screenshots/sunrise.png" width="200" alt="Sunrise in Brisbane at 24 degrees: pink and plum paper hills whose ridge rises to 38 degrees at 13:00"> | <img src="docs/screenshots/clear.png" width="200" alt="Clear day in Melbourne at 17 degrees, cool and sunny, with a red sun over green hills"> | <img src="docs/screenshots/ahead.png" width="200" alt="Handle slid along the hills to 02:25 tomorrow in Buenos Aires, showing a rainy night at 23 degrees"> | <img src="docs/screenshots/details.png" width="200" alt="Five days as small hills, the chosen day in words, and wind, humidity, visibility and pressure with their meaning"> |

| Rain | Snow | Thunderstorm | Clear night |
|---|---|---|---|
| <img src="docs/screenshots/rain.png" width="200" alt="Rain in Quito at 19 degrees, with advice to take an umbrella"> | <img src="docs/screenshots/snow.png" width="200" alt="Snow in Quebec at minus 1 degree, with a snow-covered ridge"> | <img src="docs/screenshots/storm.png" width="200" alt="Thunderstorm at night in Kinshasa, with advice to stay inside"> | <img src="docs/screenshots/night.png" width="200" alt="Clear night in Cape Town with a crescent moon, stars and lit windows in a small house"> |

## ✨ Features

- ⛰️ Slide along the hills to look ahead: the scene, temperature and advice change to that time
- 💬 Plain advice, such as "Mild and wet. Take an umbrella."
- 🎨 Its own paper colours for every kind of weather, for night, and for sunrise and sunset
- 📅 The days ahead as small hills; tap one to read about it
- 🔍 Wind, humidity, visibility and pressure, each with what it means
- 📍 Weather for your location or a city you search for
- 📴 The last weather stays available offline, labelled with its time
- 🌡️ °C / °F, remembered between launches
- 🔄 Pull to refresh

### For all ages

- Bold numbers, and a text contrast of at least 4.5:1 in every palette, checked by a unit test
- Works with large system text, and the hills are a slider for screen readers
- No flashing, and no movement when the phone's animations are turned off

The thinking behind the design is in [`docs/paper-landscape.md`](docs/paper-landscape.md).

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
    └── landscape/    # The ridge, its colours and the drawing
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
