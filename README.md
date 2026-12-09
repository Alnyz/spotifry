<div align="center">

<img src=".github/assets/banner.jpg" alt="Spotifry: Ads are for someone else. Music for your ears. An ad-free music player for Android, Linux and Windows" width="100%">

[![Download the latest release](https://img.shields.io/badge/download-latest-FF8A3D?style=for-the-badge&labelColor=2B1408)](../../releases/latest)
[![Android 7 or newer, Linux, Windows](https://img.shields.io/badge/Android%207%2B%20%C2%B7%20Linux%20%C2%B7%20Windows-FF8A3D?style=for-the-badge&labelColor=2B1408)](#download)
[![GPL-3.0 license](https://img.shields.io/badge/license-GPL--3.0-FF8A3D?style=for-the-badge&labelColor=2B1408)](LICENSE)

[**Website**](https://alnyz.github.io/spotifry/) · [**Download**](#download) · [**Features**](#features) · [**Music bot**](#discord-music-bot) · [**Disclaimer**](#disclaimer) · [**Build**](#build) · [**Discord**](https://discord.gg/HXEdru9u2y)

</div>

> [!IMPORTANT]
> Spotifry is not affiliated with or endorsed by YouTube, Google, Spotify, JioSaavn or Monochrome. Songs come from YouTube through [NewPipe Extractor](https://github.com/TeamNewPipe/NewPipeExtractor), fetched by your phone or computer itself. Two optional switches in Settings add other sources: 320 kbps reads JioSaavn's website and Lossless reads Monochrome's server, for songs they also have. There is no Spotifry server in between.

<p align="center"><img src=".github/assets/desktop-home.jpg" alt="Spotifry on Linux: the Home page with your rotation, recently played songs and the player bar" width="100%"></p>

---

<h2 align="center"><a id="features"></a>Features</h2>

| Feature | Description |
|---|---|
| Search and play | Songs, music videos, albums, artists or playlists from YouTube. The top results are prepared while you look, so a tap starts the song in under a second. |
| Artists and albums | An artist's songs and albums on one page. Play a full album or save it as a playlist. |
| Music on your phone | Plays the music files already on your phone, in Saved and in search. Short clips, WAV files, voice notes, recordings and ringtones are left out. A switch in Settings brings them back. |
| Equalizer | Ready-made sounds, or draw your own curve on a graph. A live view of the music moves behind it. |
| Crossfade | Songs overlap for 2 to 12 seconds. If both have a clear, similar beat, they line up on it, and the first 3 seconds or so of the next song are skipped to make that work. |
| Speed and pitch | Set each one separately. Kept for every song. |
| Same loudness | Quiet songs are turned up, loud ones down. |
| Skip silence | Jumps over long silent intros and endings. |
| Trim | Cut the start and end of a song yourself. Talking at the start and end of music videos is cut automatically, using [SponsorBlock](https://sponsor.ajay.app)'s shared list. |
| Sleep timer | Fades the music out and stops after a set time or at the end of the song. |
| Offline | Save songs to the phone. Recently played songs replay without using data (up to 1 GB by default; Settings lets you pick 512 MB to 5 GB, or no limit). |
| Playlists | Search, sort, reorder by hand or shuffle. Songs already in a playlist carry a small mark. A public Spotify playlist can be imported from its link. |
| Queue | Drag to reorder, swipe to remove. Shuffle spreads artists out, and smart shuffle mixes in similar songs. |
| Share | Send a song or playlist as a link, a list or a picture. |
| Lyrics | Word by word as they are sung when [BetterLyrics](https://github.com/better-lyrics/better-lyrics) has the song, otherwise line by line from [LRCLIB](https://lrclib.net). Now playing shows the previous, current and next line. Tap them to open all the lyrics. |
| Background playback | Keeps playing with the screen off. Control it from the lock screen, the notification or a home screen widget. When the queue ends, similar songs play. A song that can't play is skipped right away. |
| Discord status | Your Discord profile shows the song you are playing. Off until you turn it on. On a computer: Settings, with the Discord app open. On a phone: Connect Discord in Settings. The phone way is unofficial: it can stop working, and Discord could act against accounts that use it. |
| Data saver | Lower quality on mobile data. Wi-Fi stays at high quality. |
| 320 kbps from JioSaavn | Off by default, switch in Settings. If JioSaavn has the song (matched by title, artist and length), it plays at 320 kbps instead of YouTube's roughly 160 kbps. Unofficial: it reads JioSaavn's public website, has mostly Indian music, and may not work outside India. Without a sure match, the song plays from YouTube. |
| Lossless (Monochrome) | Off by default, switch in Settings. If Monochrome has the song (matched by title, artist and length), it plays as lossless FLAC, which uses 5 to 10 times the data. Unofficial: the server isn't ours and can stop working any day. Without a sure match, the song plays from YouTube. Now playing says Lossless or Hi-Res Lossless, and tapping that label shows the path the sound takes. |
| Your rotation | Your minutes, plays, songs, artists and days, your top songs and artists, and a calendar of the days you played. It stays on your device. |
| Backup | Saves your playlists, saved songs list, history, listening, settings and trims into one `.zip`. Restore it on a new phone or after a reinstall. The audio files are not in it, so saved songs download again. |
| Look | Light, dark or follow the phone, pure black, and any accent colour, including your wallpaper's. |
| Updates | The app tells you when a new version is out and installs it. |
| Error log | Settings → About → Copy error log copies the last problems, with your app and Android version, to paste into a bug report. It is kept only on your phone and never sent anywhere. |

---

<h2 align="center"><a id="discord-music-bot"></a>Discord music bot</h2>

The desktop app can play your music into a Discord voice channel through a bot of your own. Friends in the channel use slash commands to add songs, see the queue and skip. The bot only runs while Spotifry is open on your computer, and the sound comes from your computer.

> [!WARNING]
> YouTube's rules don't allow playing its music to others. Use this for you and your friends, on your own server, at your own risk.

### 1. Create the bot

1. Go to [discord.com/developers/applications](https://discord.com/developers/applications) and click **New Application**. Give it any name.
2. Open **Bot** and click **Reset Token**, then copy the token. Keep it private: anyone who has it can control your bot.
3. Optional: on the same page, turn on **Server Members Intent**. Without it, when you pick DJs you can only choose people who are in a voice channel at that moment.

### 2. Connect it to Spotifry

1. In Spotifry, open **Settings → Discord → Music bot**.
2. Paste the token and click **Save**. The token stays on your computer only and is never included in backups.

### 3. Add it to your server

Click **Add the bot to a server**. Discord opens in your browser, where you pick the server. The bot only asks for permission to connect and speak in voice channels.

### Commands

Join a voice channel first, then type:

| Command | What it does | Who can use it |
|---|---|---|
| `/play <song>` | Plays the song, or adds it to the queue. The bot joins your channel if it isn't in one. | Everyone |
| `/queue` | What's playing and what's next | Everyone |
| `/nowplaying` | Shows the player card with buttons | Everyone |
| `/playlist <name>` | Plays one of your playlists. This replaces the queue. | DJs |
| `/skip` | Next song | DJs |
| `/pause`, `/resume` | Pause and play again | DJs |
| `/leave` | The bot leaves the voice channel | DJs |

Only people in the bot's voice channel can use the commands. The bot leaves by itself 30 seconds after everyone else has left the channel.

### Who's a DJ, and where the bot answers

On the Music bot page you can:

- **Add DJs** by role or by person. You're always a DJ, so nobody can lock you out.
- **Limit which channels it answers in.** If someone types a command in another channel, the bot replies privately to tell them where it answers. It always answers you, in any channel.

---

<h2 align="center"><a id="download"></a>Download</h2>

### Android

<a href="https://www.appsapk.com/spotifry/?utm_source=dev_share&utm_medium=referral&utm_campaign=222967&ref=p160"><img src="https://developers.appsapk.com/badge/222967.svg" alt="Get it on AppsApk" width="180" height="54"></a>

1. On your phone, open [Releases](../../releases) and download the newest `spotifry-x.y.z.apk`.
2. Open the file. Android asks whether your browser or file manager may install apps. Allow it once.
3. After that the app tells you when an update is out and installs it. Your songs and playlists stay.

Needs Android 7 or newer.

### On iPhone (beta)

Spotifry is not on the App Store yet. The beta is a file ending in `.ipa`, and you install it with a helper app. Pick one:

- **AltStore** (Windows or Mac) and **SideStore** (the phone alone, after a first setup) both have a free plan.
- **Sideloadly** (Windows or Mac) installs a file you pick.

1. Install one of these helper apps and follow its own setup.
2. In AltStore or SideStore, add the source `https://alnyz.github.io/spotifry/ios/source.json`. Spotifry then shows up in its list and updates by itself. With Sideloadly, download `Spotifry-x.y.z-beta-ios.ipa` from the iPhone (beta) release on [Releases](../../releases) and pick it in the app.
3. Sign in with your Apple ID in the helper app. A free Apple ID is enough.

What to expect with a free Apple ID:

- The app stops opening after 7 days. Refresh it in the helper app (AltStore and SideStore can do it on their own while the phone is on your Wi-Fi).
- You can have 3 apps installed this way at a time.

Needs iOS 16 or newer. It is a beta, so things can break.

### Linux and Windows

On [Releases](../../releases), pick the newest one named **Spotifry desktop**.

- **Linux:** download `Spotifry-x.y.z-x86_64.AppImage`, make it executable (`chmod +x`) and open it. It needs `mpv` and `ffmpeg` installed.
- **Windows:** download the `.msi` and run it. I don't have a Windows PC myself; each version is built and started on a Windows machine on GitHub with all tests passing.

The desktop app looks like the phone app. It has Your rotation, lyrics and the sound settings, restores a phone backup, and updates itself from Settings.

> [!NOTE]
> YouTube changes its site from time to time. When that breaks search or playback, it stays broken until NewPipe Extractor is fixed and a new Spotifry release comes out.

---

<h2 align="center"><a id="disclaimer"></a>Disclaimer</h2>

- **Free and non-commercial.** Spotifry is open-source software for personal use and learning. It makes no money: no ads, no paid features, no subscriptions, no donation requests in the app.
- **A client, not a service.** It shows content that YouTube and YouTube Music already make public, much like a web browser does. With the 320 kbps or Lossless switch on, it also reads JioSaavn's or Monochrome's public servers. Everything runs on your device, and the app collects no account or personal data.
- **No hosting.** Spotifry does not host, upload or share any music or video. Songs stream from YouTube's servers (or JioSaavn's or Monochrome's, if you turn those switches on) and belong to their copyright owners. Songs you save, and songs kept for quick replay, stay on your own device.
- **Support the artists.** If you can, subscribe to [YouTube Music Premium](https://www.youtube.com/musicpremium) or [Spotify Premium](https://www.spotify.com/premium/), buy their music or go to their shows. Spotifry is a hobby project and doesn't replace any of that.
- **No affiliation.** Not affiliated with, funded, authorized or endorsed by YouTube, Google LLC, Spotify AB, Apple, JioSaavn, Monochrome, BetterLyrics, SimpMusic, Deezer, NetEase, LRCLIB, Lastwave Lyrics, SponsorBlock, or any of their affiliates. All trademarks belong to their owners.
- **As is.** Spotifry comes without warranty of any kind, as the [GPL-3.0 license](LICENSE) says. You are responsible for how you use it, for following the terms of the services it connects to, and for the laws of your country.

---

## Build

```sh
./gradlew assembleRelease              # Android APK
./gradlew :desktop:run                 # desktop app (needs mpv)
```

Without a release key, the build is signed with your debug key. The release key is read from `~/keys/spotifry-keystore.properties` and never goes into this repository.

The iPhone beta is published by starting the `ios` workflow by hand with "release" ticked. Its tag `ios-vX.Y.Z-beta` takes the Android version number, so a second run on the same version replaces the files of that pre-release; give it a new version number for a separate beta.

## Credits

- [NewPipe Extractor](https://github.com/TeamNewPipe/NewPipeExtractor) (GPL-3.0) for reading YouTube
- [Media3 / ExoPlayer](https://github.com/androidx/media) for playback
- [BetterLyrics](https://github.com/better-lyrics/better-lyrics) for word-timed lyrics
- [LRCLIB](https://lrclib.net) for lyrics
- [Lastwave Lyrics](https://clashgram.org) for word-timed lyrics
- [SimpMusic Lyrics](https://lyrics.simpmusic.org) by [maxrave-dev](https://github.com/maxrave-dev/SimpMusic)
- [Deezer](https://www.deezer.com) and [NetEase Cloud Music](https://music.163.com) for word-timed lyrics, only when you leave their switches on: Spotifry reads their public pages unofficially and is not affiliated with them
- [SponsorBlock](https://sponsor.ajay.app) for the parts of music videos that aren't music
- [JioSaavn](https://www.jiosaavn.com), only if you turn on the 320 kbps switch: Spotifry reads its public website, unofficially, and is not affiliated with it
- [Monochrome](https://monochrome.st), only if you turn on the Lossless switch: Spotifry reads its track server, unofficially, and is not affiliated with it
- [MusicBrainz](https://musicbrainz.org) for song years
- [Haze](https://github.com/chrisbanes/haze) for the glass effect
- [Mochy Music](https://github.com/realidkroo/Mochy-Music) (GPL-3.0), which the equalizer page and filters and the beat analysis were adapted from (see `licenses/`)
- [AutoEq](https://github.com/jaakkopasanen/AutoEq) (MIT), whose headphone measurements the Headphone tab on the equalizer page reads
- [Albert Sans](https://github.com/usted/Albert-Sans) font (SIL Open Font License, see `licenses/`)
- [Bodoni Moda](https://github.com/indestructible-type/Bodoni) font, for your name on the first-launch name page (SIL Open Font License, see `licenses/`)

## License

GPL-3.0, see [LICENSE](LICENSE). Spotifry is GPL-3.0 because NewPipe Extractor, which it uses, is GPL-3.0.
