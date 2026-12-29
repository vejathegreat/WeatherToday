# Paper landscape

**Why:** the first redesign looked like every other weather app. This one should be recognisable at a glance and work for all ages.

**Idea:** the ridge of the hills *is* the temperature over the next 24 hours, so the picture is also the forecast.

**Approaches considered:** a paper landscape (chosen: most recognisable), a poster of big words (its plain sentence is kept), and a 24-hour dial (takes learning).

## Design
- Flat paper layers: sky, far hills, temperature ridge, ground. One palette per condition, plus night and sunrise/sunset. The sun or moon stands where the time of day puts it.
- A plain sentence from fixed rules: how it feels, what stands out, what to take.
- Slide or tap along the ridge to look ahead. The scene changes to that time; "Back to now" returns.
- Days on the ground; tapping one explains it in words.
- Other readings come with their meaning.

## For all ages
- Bold numbers, text contrast of at least 4.5:1 in every palette (unit tested), touch targets of at least 48 dp.
- Words beside icons, large system text without clipping, the ridge usable as a slider in TalkBack.
- No flashing, and no movement when animations are turned off.

## Not included
Mascots, new permissions, new services. Search, saved city, offline use and units work as before.

## Parts
1. `domain/model/Advice.kt`: `advice()`, `feel()` and the meanings of readings. Unit tested.
2. `ui/landscape/Ridge.kt`: `Ridge`, its smooth curve and `momentAt()`. Unit tested.
3. `ui/landscape/PaperPalette.kt`: colours. Contrast unit tested.
4. `ui/landscape/Scene.kt`: drawing. `ui/WeatherContent.kt`: layout, slider, days, readings. UI tested.
