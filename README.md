# Summit

A calm, fast home screen for Android TV. Summit puts live TV one press away, keeps your favourite apps in reach,
and shows the time, date and weather at a glance. It is available in English, Nepali, Hindi, Chinese and Arabic, with local date formats and an
optional regional calendar. It is built to stay light on 1 GB TV boxes.

**[Get it on Google Play](https://play.google.com/store/apps/details?id=np.exendahal.summitlauncher)**, or download
the APK from [Releases](../../releases).

![Home](screenshots/home.png)

## Features

### Home
- **Watch TV** first: one press of OK opens your TV input (HDMI, AV, antenna) or live-TV app.
- **Continue**: the apps you used last, with how long ago (needs usage access, which Summit asks for at the end of setup; see
  [Show recent apps](#show-recent-apps-usage-access)).
- **Favourites**: your pinned apps; hold OK to pin, unpin or move them.
- Large clock with the date (and an optional regional calendar date) and a daily health tip.
- **Now playing**: an equalizer on the Continue card of the app playing music in the background (Spotify, YouTube
  Music...), plus its artwork, title and artist beside the clock where the TV allows notification access (see
  [Show what's playing](#show-whats-playing-notification-access)).
- Header with Home, Apps and Settings, a weather chip that opens a full forecast, voice search and the TV's own settings.

### Apps
Every installed TV app in one alphabetical grid. Holding OK (or pressing Menu) opens a side panel to pin to
Favourites, move, open app info or uninstall.

| Apps | App menu |
|---|---|
| ![Apps](screenshots/apps.png) | ![App menu](screenshots/app-menu.png) |

### Settings
Android TV style lists with a live preview of Home beside them, so every change is visible as you make it.
Inside **Screensaver**, the preview shows the screensaver instead.

| Settings | Screensaver preview |
|---|---|
| ![Settings](screenshots/settings.png) | ![Screensaver settings](screenshots/settings-screensaver.png) |

| Category | Options |
|---|---|
| Theme | Mode (auto by time, dark, light), wallpaper (built-in, [community](#community-wallpapers) or a picture from the TV), wallpaper dim, colour (from wallpaper, coral, green or 9 custom colours), contrast, animations |
| Font | Text size, regional digits |
| Language | English, Nepali, Hindi, Chinese (Simplified) and Arabic with local date formats, time format, calendar |
| Weather | Location (current or any city), units, show on Home |
| Home screen | Watch TV tile, Continue row, favourites order, health tip |
| Live TV | TV input or app, open Watch TV when the TV starts |
| Icons & tiles | Tile size, tile shape (rounded or square), app names (always, when selected, off) |
| Screensaver | Use as screensaver, move clock to protect the screen, dim at night |

With **Colour › From wallpaper**, a picture wallpaper sets the theme colour to the closest of the 9 colours.

### Community wallpapers
Besides the built-in illustrations, Summit offers mountain wallpapers from this repository's
[`wallpapers/`](wallpapers) folder. When the TV is online it checks the list once a day; a wallpaper is downloaded the
first time it is picked and then works offline, so new wallpapers never make the app bigger. Anyone can add one with a
pull request; see [wallpapers/README.md](wallpapers/README.md).

### First-run setup
A short guided setup in the same style, with a live preview of Home: where you watch TV, favourite apps, wallpaper,
look (mode and colour) and language. Every choice applies immediately and can be changed later in
Settings; **Settings › Run first-time setup** opens it again.

![Setup](screenshots/setup.png)

### Ambient screensaver
A quiet clock with the dates, weather, health tip and what's playing over a faded wallpaper. The remote's play/pause
key pauses the music without closing it. It shifts every minute to
protect the screen from burn-in and dims at night. See [Set Summit as the screensaver](#set-summit-as-the-screensaver).

![Screensaver](screenshots/screensaver.png)

## OS support

| | |
|---|---|
| Platform | Android TV and Google TV (leanback launcher apps) |
| Android version | 8.0 (API 26) or newer; targets Android 14 (API 34) |
| Tested on | Xiaomi Mi TV (MiTV-AXSO0), Android 9 |
| Memory | Designed for 1 GB boxes |
| Not supported | Phones and tablets (it is a TV launcher), Fire TV (Amazon blocks third-party home screens) |

Notes by version and device:
- **Picture wallpapers** ask for photo access: *Files and media* on Android 8–12, *Photos* on Android 13 and newer.
- **Google TV** devices give their stock launcher priority over other home screens, and some builds do not allow
  another home screen at all; Summit then still runs from the app list. See
  [Set Summit as the home screen](#set-summit-as-the-home-screen).
- **Screensaver settings** are missing on some TVs (Mi TV shows a photo-album picker instead), so Summit can set
  itself as the screensaver after a one-time grant.
- **Usage access** (for the Continue row) has no settings page on some TVs, including the Mi TV. Grant it once over
  ADB instead; see [Show recent apps](#show-recent-apps-usage-access).

## Set Summit as the home screen

**Option A: from Summit.** Until Summit is the home screen, Home shows a banner, *Set Summit as your home screen*.
Press OK on it, then **Open settings**. Depending on the TV this shows Android's *Use Summit as home* prompt (Android
10 and newer), the home-app chooser, or the TV's settings.

**Option B: from the TV's settings.** Open **Settings › Apps › Default apps › Home app** (on some TVs
**Settings › Device Preferences › Home screen**) and choose **Summit**. Or press the Home button just after installing
Summit: if the TV asks which app to use, pick **Summit** and then **Always**.

**Option C: over ADB**, for TVs without either menu:
```sh
adb connect <tv-ip-address>
adb shell cmd package set-home-activity np.exendahal.summitlauncher/.HomeActivity
```

Press Home to check. If the stock launcher still opens, the TV gives it priority over other home screens (common on
Android TV and Google TV). Find its package name, then turn it off for the current user:
```sh
adb shell cmd package resolve-activity -a android.intent.action.MAIN -c android.intent.category.HOME
adb shell pm disable-user --user 0 com.google.android.tvlauncher   # use the package name printed above
```
To undo, run `adb shell pm enable com.google.android.tvlauncher` (or the name you disabled), or choose the stock launcher
again in the TV's settings. Some Google TV builds do not allow this at all; Summit still runs from the app list.

## Show recent apps (usage access)

The **Continue** row on Home lists the apps you used last. Android only shares that list with apps given the
special **Usage access** permission, so the row is empty until you allow it. Summit asks once at the end of setup, and
until it is allowed, Continue shows a **Show recent apps** tile.

**Option A: from Summit.** Press OK on **Show recent apps**, or **Allow** when setup asks. This opens the TV's usage
access page: choose **Summit** and turn on **Permit usage access**.

**Option B: from the TV's settings.** Open **Settings › Apps › Special app access › Usage access**, choose **Summit** and
turn it on.

**Option C: over ADB**, for TVs without a usage access page (including the Mi TV, where Summit shows the path above
instead):
```sh
adb connect <tv-ip-address>
adb shell appops set np.exendahal.summitlauncher GET_USAGE_STATS allow
```

Go back to Home and the row fills in. To turn it off again, switch it off on the same page, or run the ADB command
with `default` in place of `allow`. **Settings › Home screen › Continue row** hides the row without changing the
permission.

## Show what's playing (notification access)

Home and the screensaver show what another app is playing, such as Spotify or YouTube Music. Android only shares
that with apps given **notification access**. Summit uses it for nothing else and reads no notifications.

**Option A: from the TV's settings.** Open **Settings › Apps › Special app access › Notification access** and turn on
**Summit**.

**Option B: over ADB**, for TVs without that page:
```sh
adb connect <tv-ip-address>
adb shell cmd notification allow_listener np.exendahal.summitlauncher/np.exendahal.summitlauncher.MediaListener
```

To turn it off, switch it off on the same page or run the command with `disallow_listener`.

Without it, Summit still marks the playing app's Continue card, guessing the app from usage access. That is all
low-RAM TVs such as the Mi TV can show: Android never grants notification access on them, from Settings or ADB. YouTube's TV app usually
stops when you press Home, even with Premium, so there is nothing to show; YouTube Music and Spotify keep playing.

## Back up settings

Installing a different build (for example the GitHub version over the Play version) erases Summit's settings. On
Android 9 and 10, **Settings › Back up settings** saves them, with your favourites, to `Download/summit-backup.json`.
After reinstalling, choose **Restore backup** on the first setup screen to go straight to Home with them. Both steps
ask once for storage access. A picture you chose as wallpaper is not included; pick it again.

The option is hidden on Android 11 and newer, where a reinstalled app can't read the file back.

## Set Summit as the screensaver

**Option A: from Summit (any TV).** Android only lets an app change the system screensaver after a one-time grant:

1. Connect to the TV with `adb connect <tv-ip-address>`.
2. Grant the permission:
   ```sh
   adb shell pm grant np.exendahal.summitlauncher android.permission.WRITE_SECURE_SETTINGS
   ```
3. On the TV, open **Settings › Screensaver** in Summit and turn on **Use as screensaver**.

Turning it off again restores the screensaver Summit replaced. Without the grant, the option opens the TV's own
screensaver settings, or shows the command above on TVs that have none.

**Option B: from the TV's settings.** On TVs with a standard screensaver menu, open
**Settings › Device Preferences › Screen saver** and choose **Summit ambient**. **When to start** sets the delay.

**Option C: over ADB only**, without the grant:
```sh
adb shell settings put secure screensaver_components np.exendahal.summitlauncher/.AmbientDreamService
adb shell settings put secure screensaver_enabled 1
```

To try it straight away, start the screensaver with
`adb shell am start -n com.android.systemui/.Somnambulator`; any button returns to Home.

## How it works

### Weather location
By default weather follows the TV's current location, found once a day from its public IP address (ipapi.co,
falling back to ipwho.is). The detection is city-level and stops once you choose a city. Open the weather chip on
Home (or **Settings › Weather › Location**) to use the current location or search any city through Open-Meteo
geocoding.

## Contributing
Bug reports, ideas and pull requests are welcome.

- **Report a bug** with the *Bug report* form under Issues. Include the TV or box model, Android version and the remote
  buttons that lead to the problem; for crashes, attach `adb logcat -d > summit-log.txt`.
- **Suggest a feature** with the *Feature request* form, describing how it would work with a TV remote.
- **Add a wallpaper** by following [wallpapers/README.md](wallpapers/README.md).
- **Improve a translation.** Most languages were machine-translated and welcome a native speaker's review; they live in
  `app/src/main/res/values-<language>/`. New text must be added to every language the app
  offers (listed in `app/src/main/res/xml/locales_config.xml`): the PR check fails otherwise. Other languages have
  translation folders too, but are not offered until someone asks for them.
- **Open a pull request** using the template: say what changed and how you tested it, make sure
  `./gradlew assembleProdDataRelease testFakeDataDebugUnitTest lintProdDataRelease` passes, and add screenshots for
  UI changes.

## Privacy
Summit has no account, ads or tracking. See the [privacy policy](https://exendahal.github.io/summit_android_tv_launcher/privacy-policy/).

## License
Summit is released under the [MIT License](LICENSE).

It includes the calendar month table from `nepali-date-converter` 3.4.2, also under the MIT License.
