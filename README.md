# tv-launcher

Glass is a home screen for the TCL Google TV in the living room. It shows the apps
you pin, a local Continue watching list, weather for Košice, what is playing, and a
PS5 shortcut. It has no ads, recommendations or tracking. The only network calls go
to Open-Meteo for weather and, when a token is set, TMDB for new releases.

| | |
|---|---|
| Package | `com.filip.glass` |
| Target | Google TV, Android 12 or later |
| Stack | Kotlin, Jetpack Compose for TV |

## What it does

| Feature | Detail |
|---|---|
| Layouts | Spotlight (hero and rows), Dashboard, Minimal, Sidebar |
| Themes | Glass, Omarchy |
| Apps | Add, remove and reorder (hold OK on a tile) |
| Continue watching | Records title, episode, art and progress from media sessions, stored on the TV |
| New on your apps | Recent Netflix, Disney+, Max and Prime Video titles in SK from TMDB |
| Weather | Open-Meteo forecast for Košice, opened from the weather chip |
| Now playing | Track, art and play/pause/skip for any media app |
| HDMI | Switch to an input; a PlayStation on CEC gets its own tile |
| Privacy | Shield chip counting how many of the `scripts/debloat.sh` apps are disabled |

Continue watching only lists what was played after the launcher was installed, and only from
apps that publish media session metadata. Google TV's own Continue watching row comes from
Google's servers and third-party launchers cannot read it.

## Layout

```
app/src/main/java/com/filip/glass/
  MainActivity.kt   HomeModel.kt   Store.kt
  Tile.kt           catalog of apps and HDMI inputs
  NowPlaying.kt     media sessions and the notification listener service
  WatchHistory.kt   local Continue watching list
  Weather.kt        Open-Meteo client
  Releases.kt       TMDB client
  Privacy.kt        how many debloat.sh apps are disabled, for the privacy chip
  ui/               screens, widgets and themes
scripts/
  install.sh        build, install, grant media access, compile profile
  home.sh           make Glass or the stock launcher the home screen
  debloat.sh        disable or re-enable TCL and Google ad/telemetry apps
```

## Build

Requires JDK 17 and the Android SDK (platform 37.1, build-tools 36).

```sh
./gradlew assembleRelease
```

For New on your apps, put a TMDB API read access token in `local.properties`:

```properties
tmdb.token=<token>
```

Without a token the Spotlight hero shows Continue watching, the focused app or a greeting.

## Usage

Connect to the TV with wireless debugging (`adb pair`, then `adb connect`), and set
`ANDROID_SERIAL` when more than one device is attached.

| Command | What it does |
|---|---|
| `scripts/install.sh` | Build the release APK, install it, allow media session access |
| `scripts/home.sh glass` | Disable the Google TV launcher and make Glass the home screen |
| `scripts/home.sh stock` | Enable the Google TV launcher and make it the home screen again |
| `scripts/debloat.sh disable` | Disable TCL ad, demo and telemetry apps |
| `scripts/debloat.sh enable` | Re-enable the same apps |

Every change is a reversible `pm disable-user`; nothing is uninstalled. Settings in the
launcher also has a Google TV home button that opens the stock launcher while it is enabled.
