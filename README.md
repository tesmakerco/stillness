# Stillness

A meditation app for Android TV and Google TV. It works offline: it cannot reach the network, your storage or a
microphone. No accounts, no ads.

| | | | |
|---|---|---|---|
| ![Golden light](app/src/main/res/drawable-nodpi/view_glow.jpg) | ![Sunset sea](app/src/main/res/drawable-nodpi/view_sea.jpg) | ![Northern lights](app/src/main/res/drawable-nodpi/view_aurora.jpg) | ![Fireplace](app/src/main/res/drawable-nodpi/view_fire.jpg) |
| ![Flowing colour](app/src/main/res/drawable-nodpi/view_silk.jpg) | ![Breathing light](app/src/main/res/drawable-nodpi/view_breath.jpg) | ![Under the sea](app/src/main/res/drawable-nodpi/view_deep.jpg) | ![Misty mountains](app/src/main/res/drawable-nodpi/view_dawn.jpg) |

Pick a session, a scene (8), a sound (13) and a time (1 to 5 minutes, 10, 15, 20, 30, 45, an hour, or Unlimited), then Begin. The time left stays on screen. Unlimited plays until stopped and shows no clock unless paused.

- **Meditate**: the sound fades over the last 8 seconds, three bells ring and the picture dims. The menu comes back 45 seconds later and the TV may sleep.
- **Wake up**: starts dim and quiet, grows brighter and louder over the first third (3 minutes at most), ends with the bells.
- **Bedtime**: the picture darkens and the sound falls all the way through. No bells. The screen stays black for 30 minutes, then the TV may sleep.

While it plays: OK pauses, left and right change the scene, up and down change the sound, Back returns to the menu. Leaving the app stops it. Choosing a sound in the menu plays it for up to 30 seconds.

## Build and install

You need a TV with Android 11 or later, a JDK (17 or 21) and the Android SDK (platform 34). The repo is large,
because the scenes are 4K video.

```
export JAVA_HOME=/path/to/jdk ANDROID_HOME=/path/to/Android/Sdk
./gradlew testReleaseUnitTest assembleRelease
```

The first build downloads Gradle and the Android build tools. The app is signed with your own debug key
(`~/.android/debug.keystore`; Android Studio makes one). To put it on the TV, switch on developer options and
network debugging there, then:

```
adb connect TV-ADDRESS:5555
adb -s TV-ADDRESS:5555 install -r app/build/outputs/apk/release/app-release.apk
```

It has been used on one TCL Google TV. Reports from other sets are welcome.

## For other apps

- Open `stillness://timer?seconds=600` to start a countdown at once, replacing any that is running. 5 to 43200 seconds, or 0 for unlimited. Optional `&sound=warm_pads&scene=glow`, with the file names in `Library.java`.
- `stillness://pause`, `stillness://resume` and `stillness://stop` do nothing unless a session is on, and never bring the app to the front. Anything else is ignored (`Link.java`).
- It can tell one other app of yours how the timer goes, with the broadcast `com.tesmakerco.stillness.STATE`: `state` (running, paused, stopped, finished) and the longs `total_ms`, `left_ms` (both -1 when unlimited) and `ends_at_ms` (clock time, 0 unless running with an end). This is off. To use it, put that app's package in `COMPANION` in `MainActivity.java` and add `<queries><package android:name="that.package" /></queries>` to the manifest.
- A short interruption, such as another app talking, silences the music but not the timer.

## Inside

- `LoopSound` and `LoopVideo` loop with no gap by feeding the decoder the start of the file after the end. `SessionClock` is the timer, `Kind` the loudness and darkness of each session, `Link` the links; all three are unit tested.
- Music and bells: `tools/music.c`, then `ffmpeg -f s24le -ar 48000 -ac 2 -i X.raw -af aresample=osf=s16:dither_method=triangular X.flac`. Nature sounds: real recordings, looped by `tools/nature-all.sh`. Scenes: `tools/make-videos.sh` (H.264, 1080p, 30 frames a second) and `tools/make-scenes.sh` (10-bit HEVC, 1440p or 4K, 60 frames a second). No B-frames: `LoopVideo` relies on that. Sources: `CREDITS.md`.

## License

The code and the scenes, music and bells made by it are MIT, see [LICENSE](LICENSE). The recordings, the fireplace
video and the lettering come from other people and keep their own licenses: see [CREDITS.md](CREDITS.md). In
particular `gentle_rain.flac` is CC BY-SA 4.0, and the fireplace video is CC BY 3.0.
