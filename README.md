# Soundboard

![Soundboard icon](docs/icon.svg)

> Play short clips directly from the watch speaker.

I wanted a quick soundboard that did not need a phone companion, so I made this
as a standalone Wear OS app. It is designed around a round screen and short,
one-tap interactions.

## Status

Recording, local audio import, playback, bezel scrolling and Myinstants search
are implemented. Audio playback still depends on what the watch media system can
decode.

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

## Requirements

- Wear OS watch running Android API 28 or newer
- Microphone permission for recording
- Audio permission for importing files on newer Android versions

## Install it

Download `Soundboard-debug` from the Actions tab and install it while Wireless
debugging is enabled:

```text
adb install -r app-debug.apk
```

## Build it yourself

```text
gradlew.bat assembleDebug
```

The generated APK is in `build/outputs/apk/debug/`.

## Notes

Files copied with WearFiles can be found in `Download/Received`. The app keeps
files on the watch and does not open an upload server. An unusual audio format
may still refuse to play if the watch decoder does not support it.

## License

No separate license has been added yet. If you want to reuse the code, ask
first.
