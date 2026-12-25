# tv-launcher

Glass is a home screen for the TCL Google TV in the living room. It shows the apps
you pin, a local Continue watching list, weather for Košice, what is playing, and a
PS5 shortcut. It has no ads, recommendations or tracking. The only network calls go
to Open-Meteo for weather and, when a token is set, TMDB for new releases.

| | |
|---|---|
| Package | `com.filip.glass` |
| Target | Google TV, Android 12 or later |
| Stack | Kotlin, Jetpack Compose |

## What it does

| Feature | Detail |
|---|---|
| Layout | A hero for the focused item above rows: Continue watching, Apps, New on your apps, Inputs |
| Themes | Glass (frosted glass) and Omarchy (Tokyo Night terminal), switched in Settings |
| Apps | Add, remove and reorder (hold OK on a tile) |
| Continue watching | Records title, episode, art and progress from media sessions, stored on the TV |
| New on your apps | Recent Netflix, Disney+, HBO Max and Prime Video titles in SK from TMDB |
| Weather | Open-Meteo forecast for Košice, opened from the weather chip |
| Now playing | Track, art and play/pause/skip for any media app, opened from the now playing chip |
| HDMI | Switch to an input; a PlayStation on CEC gets its own tile |
| Privacy | Shield chip counting how many of the `scripts/debloat.sh` apps are disabled |
| Home button | Accessibility service that opens Glass on Home and Netflix on the Netflix button |

Google TV sends Home to its own launcher whatever the default home is, and that launcher
also handles the YouTube, Prime Video and other remote buttons. The launcher stays enabled
and the accessibility service takes over Home. It also opens Glass when the stock home
appears on its own, for example after a restart.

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
  HomeKeys.kt       accessibility service for the Home and Netflix buttons
  ui/
    theme/          colours, type and shapes of the Glass and Omarchy themes
    kit/            shared pieces: backdrop, surfaces, focus, cards, chips, bar, icons, images
    home/           home screen: top bar, hero and rows
    sheets/         settings, app picker, tile menu, weather and now playing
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

Without a token the hero shows Continue watching, the focused app or the time and weather.

## Usage

Connect to the TV with wireless debugging (`adb pair`, then `adb connect`), and set
`ANDROID_SERIAL` when more than one device is attached.

| Command | What it does |
|---|---|
| `scripts/install.sh` | Build the release APK, install it, allow media session access |
| `scripts/home.sh glass` | Allow TCL auto-start for Glass, turn on its accessibility service, make Glass the home screen |
| `scripts/home.sh stock` | Turn the accessibility service off and make the Google TV launcher the home screen |
| `scripts/debloat.sh disable` | Disable TCL ad, demo and telemetry apps |
| `scripts/debloat.sh enable` | Re-enable the same apps |

`debloat.sh` uses reversible `pm disable-user`; nothing is uninstalled. TCL blocks
accessibility services of apps without its auto-start permission, so `home.sh glass` sets
the `AUTO_START` app op. Settings in the launcher also has a Google TV home button that
opens the stock launcher; Home goes back to Glass.
