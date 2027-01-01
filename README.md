<div align="center">

<img src="docs/images/banner.svg" alt="Fluidica" width="100%">

**An offline music player for Android that takes its colours from your album art.**

[Download](https://github.com/musharrafdudekula/Fluidica/releases/latest) · [Release notes](https://github.com/musharrafdudekula/Fluidica/releases) · [Report a bug](https://github.com/musharrafdudekula/Fluidica/issues)

![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Material 3](https://img.shields.io/badge/Material%203-757575?style=for-the-badge&logo=materialdesign&logoColor=white)
![Room](https://img.shields.io/badge/Room-003B57?style=for-the-badge&logo=sqlite&logoColor=white)

![Android](https://img.shields.io/badge/Android-7.0%2B%20(API%2024)-3DDC84?style=flat-square&logo=android&logoColor=white)
![Version](https://img.shields.io/github/v/release/musharrafdudekula/Fluidica?style=flat-square&label=version)
![Account](https://img.shields.io/badge/account-not%20needed-success?style=flat-square)

</div>

## Table of Contents

- [Overview](#overview)
- [Screenshots](#screenshots)
- [Features](#features)
- [How It Works](#how-it-works)
- [Installation & Setup](#installation--setup)
- [Permissions & Network Use](#permissions--network-use)
- [Tech Stack](#tech-stack)
- [Support the Project](#support-the-project)
- [Contributors](#contributors)
- [Special Thanks](#special-thanks)
- [Legal Disclaimer & Terms of Use](#legal-disclaimer--terms-of-use)

## Overview

Fluidica plays the music already on your phone. It scans your storage, sorts your songs into albums, artists and genres, and changes its colours to match whatever is playing. You also get synced lyrics, a 5-band equalizer, crossfade and a sleep timer. There is no account to create.

> [!NOTE]
> Songs on your phone play without internet. Lyrics, artist photos, link imports and the three demo tracks need a connection.

## Screenshots

<img src="docs/images/screenshots.png" alt="Fluidica screens: Home, Now Playing, Your Library, Search, Equalizer, and Appearance" width="100%">

## Features

### What's New in v1.2.0

Sound profiles keep different settings for your car, earbuds and bedtime, and can turn on by themselves when your car or headphones connect. The album art on Now Playing also moves with the real beats in your music, and your sound settings stay when you reopen the app. See the [release notes](https://github.com/musharrafdudekula/Fluidica/releases/tag/v1.2.0) for everything in this version.

<details>
<summary><b>Library</b></summary>

- **Local scan:** Finds the music on your phone and reads its title, artist, album and genre.
- **Your Library:** Browse by playlists, songs, albums, artists, folders and downloads, and sort your songs.
- **Playlists:** Create your own, next to Liked Songs, All Music and Recently Added. Back them up to a file and restore them.
- **Edit song info:** Change the title, artist, album, genre and more. Changes are saved in the song's file.
- **Ringtone maker:** Cut any part of a song and set it as your ringtone.
- **Search:** Look up songs, artists and albums as you type, or browse by genre.
- **Home:** Quick tiles, Instant Mix, Jump back in, top artists and recently played.

</details>

<details>
<summary><b>Player</b></summary>

- **Now Playing:** Large artwork that moves with the beat, seek bar, shuffle, repeat, like and share. Swipe up for the queue, or down to minimise.
- **Synced lyrics:** Fetch lyrics from LRCLIB and tap a line to jump to it.
- **Queue:** Play next, add to queue, reorder and remove songs. It comes back when you reopen the app.
- **Mini player:** Stays at the bottom of every tab. Swipe it to skip.
- **System controls:** Play, pause, skip, seek and like from the notification or lock screen.
- **Headphones:** Headset buttons work, and music pauses when you unplug them.
- **App tour:** Five short slides on first launch, and a What's new pop-up after updates.
- **Feature requests:** Send your ideas to the developer from Settings.
- **Calls:** Music pauses when your phone rings and carries on after the call.

</details>

<details>
<summary><b>Sound</b></summary>

- **Sound profiles:** Keep separate settings for the car, earbuds, sleep or anything else. A profile can turn on when a Bluetooth or wired device connects.
- **Equalizer:** Five bands, eight presets and your own saved presets.
- **Tone control:** Quick bass, mid and treble sliders.
- **Crossfade:** Blend songs together over 2 to 10 seconds.
- **Volume normalization:** Adds a small 3 dB boost to every song.
- **Weighted shuffle:** Favours songs you play often and songs in the same genre.
- **Sleep timer:** Stops the music after up to 90 minutes, or at the end of the track or queue.

</details>

<details>
<summary><b>Appearance</b></summary>

- **Dynamic colours:** The player takes its colours from the album art.
- **Themes:** Fluidica Teal, seven more accents, Material You on Android 12 and newer, or your own colours.
- **Light and dark:** Follow your phone, or pick one.

</details>

<details>
<summary><b>Link importer</b></summary>

- **Direct links:** Paste a link to an MP3, M4A, AAC, WAV, FLAC, OGG or Opus file to save it for offline listening, in its original format and quality.
- **Tags and cover art:** Read from the file when it has them. Without a title, the song is named after its file.
- **No streaming sites:** Links from YouTube, Spotify, SoundCloud and similar services are not supported.

</details>

## How It Works

```mermaid
flowchart LR
    A["Music on your phone"] --> B["MediaStore scan"]
    L["Direct audio link"] --> C["Download and check"]
    B --> D["Room library on the phone"]
    C --> D
    D --> E["Player with equalizer and crossfade"]
    E --> F["Colours from the album art"]
    E --> G["Synced lyrics from LRCLIB"]
```

1. **Scan:** Android's MediaStore lists the music files on the phone.
2. **Store:** Songs, likes and lyrics are kept in a Room database on the phone.
3. **Play:** A foreground service keeps the music going while the app is in the background.
4. **Colour:** The Palette library picks the main colours from the artwork and the player follows them.
5. **Lyrics:** The song title and artist are sent to LRCLIB when you tap Fetch.

## Installation & Setup

### Android Installation

1. Download **Fluidica.apk** from the [latest release](https://github.com/musharrafdudekula/Fluidica/releases/latest).
2. Open it on your phone and allow installs from your browser if Android asks.
3. Allow access to music when the app opens so it can scan your songs.

Requires Android 7.0 (API 24) or newer. If you installed an earlier build signed with a different key, uninstall it first.

<details>
<summary><b>Building from Source</b></summary>

#### Requirements

- Android Studio (latest stable), or just a GitHub account for the Actions build
- JDK 21 and Gradle 9.3.1 if you build from the command line

#### 1. Clone

```bash
git clone https://github.com/musharrafdudekula/Fluidica.git
cd Fluidica
```

#### 2. Add a debug key

Debug builds are signed with a file named `debug.keystore` in the project root. It is ignored by Git, so create your own:

```bash
keytool -genkeypair -keystore debug.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
```

#### 3. Build

- **Android Studio:** open the project and run the `app` configuration.
- **GitHub Actions:** publishing a release builds the APK and attaches it automatically. You can also run **Actions → Build APK** by hand. Add your key in base64 as a repository secret named `DEBUG_KEYSTORE_BASE64` so new versions install over old ones.

No API keys are needed.

</details>

## Permissions & Network Use

| Permission or service | Why it is used |
|---|---|
| Music and audio (storage on Android 12 and older) | To find the songs on your phone |
| Notifications | To show the playback controls |
| Changing a song file | To save edited details. Android 10 and newer ask for each file |
| Changing system settings (optional) | To set a ringtone you made |
| [LRCLIB](https://lrclib.net) | Lyrics. Receives the song title and artist when you tap Fetch |
| [Deezer API](https://developers.deezer.com) | Artist photos. Receives the artist name |
| [SoundHelix](https://www.soundhelix.com) | Streams the three demo tracks |
| [Google Apps Script](https://developers.google.com/apps-script) | Feature requests. Receives your idea, app version, Android version and phone model when you tap Send request |

## Tech Stack

| Layer | Tools |
|---|---|
| App | Kotlin, Jetpack Compose, Material 3 |
| Playback | Android MediaPlayer, Equalizer and LoudnessEnhancer, foreground media service |
| Storage | Room, SharedPreferences |
| Images and colour | Coil, AndroidX Palette |
| Network | OkHttp |
| CI | GitHub Actions builds and attaches the APK |
| Built with | Google AI Studio |

## Support the Project

If Fluidica is useful to you, give the repo a star, and [open an issue](https://github.com/musharrafdudekula/Fluidica/issues) when something breaks or you have an idea.

## Contributors

- [@musharrafdudekula](https://github.com/musharrafdudekula): design, development, testing and releases.

## Special Thanks

| Project | Used for |
|---|---|
| [LRCLIB](https://lrclib.net) | Synced and plain lyrics |
| [Deezer API](https://developers.deezer.com) | Artist photos |
| [SoundHelix](https://www.soundhelix.com) | Demo tracks |
| [Outfit](https://fonts.google.com/specimen/Outfit) | The app's typeface |
| [Coil](https://coil-kt.github.io/coil/) and [OkHttp](https://square.github.io/okhttp/) | Images and networking |
| [TagLib](https://taglib.org) and its [Android library](https://github.com/Kyant0/taglib) | Reading and writing song details |
| [Jetpack Compose](https://developer.android.com/compose) | The app's interface |
| [Google AI Studio](https://aistudio.google.com) | Building and testing the app |

## Legal Disclaimer & Terms of Use

1. **Personal project.** Fluidica is a personal, non-commercial project. It is not affiliated with or endorsed by Google, Deezer, LRCLIB or SoundHelix.
2. **Your music.** Only import audio you have the right to download. Fluidica does not host or provide any music.
3. **Your data.** Your library, playlists and settings stay on your phone, unless Android's own backup is turned on.
4. **Lyrics and photos.** These come from third-party services and can be missing or wrong. Rights stay with their owners.
5. **Provided as is.** The app is provided without warranty of any kind.
6. **Licence.** This repository does not include a licence yet, so all rights are reserved by the author.
