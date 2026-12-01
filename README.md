# Soundboard

A separate Wear OS soundboard that plays clips through the watch's built-in speaker.

- Record a clip using the watch microphone.
- Scan audio already on the watch and choose which files to add. Files transferred with WearFiles appear in its `Download/Received` folder.
- Browse Myinstants' trending sounds or search by name, then download a clip directly to the watch.
- Tap a sound to play it. Long press to rename or delete it.
- The main screen puts sounds in a two-column grid. Tap a playing sound again to stop it.
- The watch bezel scrolls the list, and Back stops playback before closing the app.
- Bright red buttons match the Myinstants-inspired palette.
- Files stay on the watch. No local upload server is opened.

Built for a Galaxy Watch Ultra. Local audio import and Myinstants download still need an on-device test.

## Install on a watch

Download `Soundboard-debug` from Actions, or build locally and run
`adb install -r app-debug.apk` with Wireless debugging enabled.
