# Animations

All animations of the app, and where to find them in the code. File names are in
`composeApp/src/commonMain/kotlin/org/berlinvegan/app/`. Add a row when you add an animation.

## Change between pages

| Trigger | What moves | Code |
|---|---|---|
| Tap on a section in the bottom bar | The pages fade into each other in 200 ms | `SectionFade` in `App.kt` |
| Tap on an article, or on a place with a photo in the list | The photo grows from the card to the top of the page, the page fades in | `MovingPhoto.kt` |
| Tap on a link to another page | The page slides in from the right | `PageMove` in `App.kt` |
| Way back | The same in reverse, for the button and for the back gesture. With the gesture, the animation follows the finger | `PageMove` in `App.kt` |
| Content scrolled below the title bar | The bar fades to its own color | `barBackground()` in `TitleBar.kt` |

## Photos, favorites and events

| Trigger | What moves | Code |
|---|---|---|
| Tap on a photo in an article or on the page of a place | The photo grows from its place to the full screen in 300 ms, and back when it closes. After a swipe to another photo or a zoom, it fades out instead | `PhotoGrowth` in `PhotoViewer.kt` |
| Photo on the full screen pulled down | The photo follows the finger and gets smaller, the background fades | `Pull` in `PhotoViewer.kt` |
| Tap on the heart | The heart springs, and the phone vibrates shortly | `places/FavoriteButton.kt` |
| Other day or month in the calendar | The month slides to the side, its height adapts | `events/MonthGrid.kt` |
| Tap on a day above the list of events | The list fades out and in again. A later day comes from below, an earlier one from above | `DayChange` in `events/EventsScreen.kt` |
| Other day at the top of the list of events | The row of days glides along and keeps its speed over several days. The new day gets its color softly and grows a bit | `Follower` in `events/DayStrip.kt`, `events/DayCell.kt` |

## Map

| Trigger | What moves | Code |
|---|---|---|
| Tap on a pin | The pin springs to its larger size | `PinGrowth` in `map/PlacesMap.kt` |
| Filter or search changes the number of places | Each digit rolls to the new one like in a slot machine, the last digit stops last | `places/RollingCount.kt` |
| Place selected or closed | The sheet changes its height | `peekHeight` in `map/MapScreen.kt` |
| Tap on a group of pins or on the location button, or a pin that the sheet would cover | The map moves there | `animateCamera` in `map/PlacesMap.kt` |
| First opening of the map | A cover in the background color fades out after the first frame | `MapCover` in `map/PlacesMap.kt` |

## Pictures that move by themselves

| Where | What moves | Code |
|---|---|---|
| "About the app" | The skyline of Berlin draws itself, then the sun shimmers. After sunset with moon and stars. A tap starts it again | `more/Skyline.kt` |
| Start screen on 1 November (World Vegan Day) | By day, animals walk on a blooming earth. After sunset, vegetables light up as fireworks. A tap starts it again | `home/WorldVeganDayCard.kt`, `home/Doodles.kt` |
| Very first start, until the data is there | Gray placeholders get lighter and darker | `Placeholder.kt` |

The developer options (three quick taps on "More") show the skyline and World Vegan Day by day and by night at any time.

## Animations switched off

If the user has switched off animations in Android, the animations drawn by Compose end at once. The skyline shows the
finished picture, and World Vegan Day a still one. MapLibre moves the map by itself, and nobody has checked yet whether
it follows this setting.
