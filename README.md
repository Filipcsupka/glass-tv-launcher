# tv-launcher

Glass is a home screen for Google TV, tested on a TCL TV. It shows the apps you pin,
a Continue watching row, weather and a PS5 shortcut. It has no ads, recommendations or
tracking. The only network calls go to Open-Meteo for weather, YouTube search to find
the video of a YouTube Continue watching entry and, when a token is set, TMDB for new
releases.

| | |
|---|---|
| Package | `io.github.glasstv` |
| Target | Google TV, Android 12 or later |
| Stack | Kotlin, Jetpack Compose |

## Screenshots

<table>
  <tr>
    <th>Before: Google TV</th>
    <th>After: Glass</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/google-tv.jpg" alt="Google TV home screen" width="100%"></td>
    <td><img src="docs/screenshots/glass-home.jpg" alt="Glass home screen" width="100%"></td>
  </tr>
</table>

<img src="docs/screenshots/glass-settings.jpg" alt="Glass settings sheet over the blurred home screen" width="100%">

Google TV photographed on a TCL TV.

## What it does

| Feature | Detail |
|---|---|
| Layout | A hero for the focused item above rows: Continue watching, Apps, New on your apps, Inputs |
| Themes | Glass (see-through frosted glass; sheets blur the home screen behind them) and Omarchy (Tokyo Night terminal), switched in Settings |
| Apps | Add, remove and reorder (hold OK on a tile) |
| Continue watching | Android TV's Watch Next list, plus title, art and progress recorded from media sessions for apps that don't publish there; OK resumes the title in its app |
| New on your apps | Recent Netflix, Disney+, HBO Max and Prime Video titles in SK from TMDB |
| Weather | Chip with temperature, conditions, high/low and rain chance; opens current details, the next 12 hours and 7 days from Open-Meteo for a fixed location, Košice, set in `Weather.kt` |
| HDMI | Switch to an input; a PlayStation on CEC gets its own tile |
| Network | Wi-Fi chip with signal bars, full on Ethernet; Offline without a connection and No internet when connected without internet access; weather refreshes when the connection comes back |
| Storage | Chip with free space, shown only when less than 10% is free |
| Privacy | Shield chip counting how many of the `scripts/debloat.sh` apps are disabled |
| Home button | Accessibility service that opens Glass on Home and Netflix on the Netflix button |

Google TV sends Home to its own launcher whatever the default home is, and that launcher
also handles the YouTube, Prime Video and other remote buttons. The launcher stays enabled
and the accessibility service takes over Home. It also opens Glass when the stock home
appears on its own, for example after a restart. On a TV input such as HDMI, Home goes to
the system as usual so the TCL TV app can stop the input, and Glass then replaces the stock
home.

Continue watching reads Android TV's Watch Next list, where apps leave what you are in the
middle of and the link that resumes it, the same list Google TV's row uses. That needs
`READ_TV_LISTINGS`, which `scripts/install.sh` grants. Apps that don't publish there are
recorded from media session metadata, only after the launcher was installed. A YouTube
entry opens its video, found by title and channel; YouTube resumes from its own position.

## Layout

```
app/src/main/java/io/github/glasstv/
  MainActivity.kt   HomeModel.kt   Store.kt
  Tile.kt           catalog of apps and HDMI inputs
  MediaListener.kt  media sessions and the notification listener service
  WatchHistory.kt   local Continue watching list from media sessions
  WatchNext.kt      Android TV Watch Next list
  Resume.kt         YouTube video lookup, resuming a live media session
  Weather.kt        Open-Meteo client
  Releases.kt       TMDB client
  Privacy.kt        how many debloat.sh apps are disabled, for the privacy chip
  Network.kt        connection type, Wi-Fi signal and internet reachability, for the network chip
  Storage.kt        free internal storage, for the low storage chip
  HomeKeys.kt       accessibility service for the Home and Netflix buttons
  ui/
    theme/          colours, type and shapes of the Glass and Omarchy themes
    kit/            shared pieces: backdrop, surfaces, focus, cards, chips, bar, icons, images
    home/           home screen: top bar, hero and rows
    sheets/         settings, app picker, tile menu and weather
scripts/
  install.sh        build, install, grant media and Watch Next access, compile profile
  home.sh           make Glass or the stock launcher the home screen
  debloat.sh        disable or re-enable TCL and Google ad/telemetry apps
```

## Build

Requires JDK 17 and the Android SDK (platform 37.1, build-tools 36).

```sh
./gradlew assembleRelease
```

GitHub Actions runs `assembleRelease` and `lintRelease` on every pull request and on `main`.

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
| `scripts/install.sh` | Build the release APK, install it, allow media session and Watch Next access |
| `scripts/home.sh glass` | Allow TCL auto-start for Glass, turn on its accessibility service, make Glass the home screen |
| `scripts/home.sh stock` | Turn the accessibility service off and make the Google TV launcher the home screen |
| `scripts/debloat.sh disable` | Disable TCL ad, demo and telemetry apps |
| `scripts/debloat.sh enable` | Re-enable the same apps |

`debloat.sh` uses reversible `pm disable-user`; nothing is uninstalled. TCL blocks
accessibility services of apps without its auto-start permission, so `home.sh glass` sets
the `AUTO_START` app op. Settings in the launcher also has a Google TV home button that
opens the stock launcher; Home goes back to Glass.

## License

MIT, see [LICENSE](LICENSE). Reading the Watch Next list follows the approach of
[free-my-tv](https://github.com/simbasjungles/free-my-tv) (MIT).
