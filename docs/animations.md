# Animations

All animations of both apps, and where to find them in the code. File names without a folder of their own are in
`composeApp/src/commonMain/kotlin/org/berlinvegan/app/`. Without a note about iOS, the system moves these parts there, or
they do not move. Add a row when you add an animation.

## Change between pages

| Trigger | What moves | Code |
|---|---|---|
| Tap on a section in the bottom bar | On Android, the pages fade into each other in 200 ms | `SectionFade` in `App.kt` |
| Tap on an article, a place or the Berlin-Vegan Stammtisch | The page fades in. If the card has a photo, it grows to the top of the page, and its corners change from the ones on the card to the ones on the page. The bars around the list stay above it. The page of a place without a photo grows as a whole. On iOS, the system lets the page grow out of its row, with or without a photo | `PageMove` in `App.kt`, `MovingPhoto.kt`, for iOS `zooms(to:)` and `zooms(from:)` in `ios/BerlinVegan/RootView.swift` |
| Tap on another event or on a link to another page | The page slides in from the right | `PageMove` in `App.kt` |
| Way back | The same in reverse, for the button and for the back gesture. With the gesture, the animation follows the finger | `PageMove` in `App.kt` |
| Content scrolled below the title bar | The bar fades to its own color | `barBackground()` in `TitleBar.kt` |

## Photos, favorites and events

| Trigger | What moves | Code |
|---|---|---|
| Tap on a photo in an article or on the page of a place or of the Berlin-Vegan Stammtisch | The photo grows from its place to the full screen in 300 ms, and back when it closes. After a swipe to another photo or a zoom, it fades out instead. On iOS, the zoom of the system does this and also goes back to the photo after a swipe | `PhotoGrowth` in `PhotoViewer.kt`, for iOS `PagePhotos` in `ios/BerlinVegan/Shared/Photos.swift` |
| Photo on the full screen pulled down | The photo follows the finger and gets smaller, the background fades | `Pull` in `PhotoViewer.kt` |
| Tap on the heart | The heart springs, and the phone vibrates shortly | `places/FavoriteButton.kt`, for iOS `ios/BerlinVegan/Places/PlaceRow.swift` with the same spring |
| Other day or month in the calendar | The month slides to the side, its height adapts. The row of days scrolls to the day if it is near | `events/MonthGrid.kt`, `events/DayStrip.kt`, for iOS `ios/BerlinVegan/Events/MonthCalendar.swift` and `DayStrip.swift` next to it |
| Swipe over the events below the month | The day follows the finger to the side. A tap on a day shows it at once | `rememberDayPager` in `events/EventsScreen.kt`, for iOS `ios/BerlinVegan/Events/DayPages.swift` |

## Start screen

| Trigger | What moves | Code |
|---|---|---|
| Location allowed after a tap on the card "Open now near you" | The button becomes the position of the user. Waves run outward, and three pins of the map with the V appear one after the other. This takes at least 2.3 seconds and goes on until the position is known, then the places slide in from below. After 10 seconds without a position, a text says so. It plays only this once | `home/NearbySearch.kt`, for iOS `ios/BerlinVegan/Home/NearbyCard.swift` with the same times |

## Map

| Trigger | What moves | Code |
|---|---|---|
| Tap on a pin | The pin springs to its larger size. On iOS, the system does it | `PinGrowth` in `map/PlacesMap.kt`, for iOS `ios/BerlinVegan/Map/PlacesMap.swift` |
| Filter or search changes the number of places | Each digit rolls to the new one like in a slot machine, the last digit stops last. On iOS, the system rolls the digits that change | `places/RollingCount.kt`, for iOS `ios/BerlinVegan/Map/RollingCount.swift` |
| Place selected or closed | The panel slides up from the bottom or down again | `SlidingPanel` in `map/MapScreen.kt`, for iOS `ios/BerlinVegan/Map/MapView.swift` |
| Change between map and list | The list slides over the map from below, on Android with its cards one after the other. The way back is the same in reverse | `ListSlide` in `map/MapScreen.kt`, `CardDelay` in `places/PlacesList.kt`, for iOS `ios/BerlinVegan/Map/MapView.swift` |
| Tap on a group of pins or on the location button. On Android also a tap on a pin that the panel would cover | The map moves there | `moveCamera` in `map/PlacesMap.kt`, for iOS `ios/BerlinVegan/Map/PlacesMap.swift` |
| Phone turned while the map shows the own position | The cone at the blue dot turns with it, from a turn of 3 degrees | `map/ViewingDirection.kt`, for iOS `ios/BerlinVegan/Map/UserLocationView.swift` |
| First opening of the map | On Android, a cover in the background color fades out after the first frame | `MapCover` in `map/PlacesMap.kt` |
| 5 seconds after the opening of the map, or a move of it | On Android, the names of the sources shrink into a button | `MapAttribution` in `map/PlacesMap.kt` |

## Pictures that move by themselves

| Where | What moves | Code |
|---|---|---|
| "About the app" | The skyline of Berlin draws itself, then the sun shimmers. After sunset with moon and stars. A tap starts it again | `more/Skyline.kt`, for iOS `ios/BerlinVegan/Drawings/SkylineView.swift` |
| Start screen on 1 November (World Vegan Day) | By day, animals walk on a blooming earth. After sunset, vegetables light up as fireworks. A tap starts it again | `home/WorldVeganDayCard.kt`, `home/Doodles.kt`, for iOS `ios/BerlinVegan/Drawings/WorldVeganDayCard.swift` |
| Start screen on the very first start, until the data is there | Gray placeholders get lighter and darker | `Placeholder.kt`, for iOS `ios/BerlinVegan/Shared/Placeholders.swift` |

In the app for testers, the developer options under "More" show the skyline and World Vegan Day by day and by night at
any time.

The skyline and World Vegan Day never end, so they limit how often they change: the shimmer to 15 times per second, World
Vegan Day to 30. Otherwise they need energy all the time. The placeholders have no limit, because they disappear after the
download.

## Animations switched off

If the user has switched off animations in Android, the animations drawn by Compose end at once. The skyline shows the
finished picture, and World Vegan Day a still one. Neither reacts to a tap then, because there is nothing to play again.
MapLibre does not know this setting, so `moveCamera` in `map/PlacesMap.kt` lets the map jump instead. `Motion.kt` has the
check for animations that Compose does not draw. The search for places nearby then shows a still picture, and only until
the position is known.

On iOS, the setting is "Reduce Motion". The system replaces its own movements, for example a photo fades in instead of
growing. Everything else has to ask for `accessibilityReduceMotion`, or in UIKit for
`UIAccessibility.isReduceMotionEnabled`: the drawings, the heart, the digits, the days and months, the map, its list,
the card of the selected place, the cone at the own position, the placeholders and the search for places nearby.
