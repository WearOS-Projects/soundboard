# Soundboard

![Soundboard icon](docs/icon.svg)

Soundboard is a simple clip player for Wear OS. I wanted something that could
play short sounds directly from the watch speaker without needing my phone.

## What it does

- Records a clip with the watch microphone.
- Finds audio already stored on the watch so I can choose what to import.
- Plays clips through the watch speaker.
- Lets me rename or delete clips with a long press.
- Searches Myinstants and downloads clips straight to the watch.
- Uses the bezel to scroll, and the Back button stops playback before leaving.

The layout is a two-column grid with the bright red buttons inspired by
Myinstants. Files stay on the watch; the app does not open an upload server.
Files copied with WearFiles can be found in `Download/Received`.

## Install it

Download `Soundboard-debug` from the Actions tab and install it while Wireless
debugging is enabled:

```text
adb install -r app-debug.apk
```

To build locally, run `gradlew.bat assembleDebug` with Android Studio's JDK and
Android SDK installed.

This was built on a Galaxy Watch Ultra. Audio support depends on what the watch
media system can decode, so an unusual file format may still refuse to play.
