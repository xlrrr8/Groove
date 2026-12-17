# Groove · Afterglow Sage

A personal Android music player for Android 10 or later. Java handles media, storage and playback. A bundled WebView renders the Sage interface offline with Nunito. Playback works offline. Update checks use GitHub. Song details and artwork come from local files and your manual edits.

## [Download Groove for Android](https://github.com/xlrrr8/Groove/releases/latest/download/Groove.apk)

**Moving from a preview** — Groove 0.1.18 is the first production build. It installs alongside previous versions. Keep the old app installed if you want its listening history, favorites or edits. They do not transfer automatically. Grant the new app music access and use its Settings menu for future updates.

Groove sends the current album artwork to Android’s lock screen and notification controls. Your Android version and lock screen settings determine its appearance.

Swipe left or right on the cover or mini player to change tracks. Swipe down on the cover to minimize Now Playing and keep listening. The player background uses colors from the cover, with Sage as the fallback.

Open **Settings → Edit covers and song details** to edit a title, artist or album and choose artwork. You can apply a cover to every track with the same artist across albums. Groove stores these edits privately on the device. Restoring the original details affects only the selected track. Clearing app data or uninstalling removes your edits.

## Song options

Long-press a song to play it next, manage the queue, edit it, open its album or artist, see details or share the original file. Back retraces your steps and restores your search.

Use **Refresh library** in Settings to reload the local Android music index. Refreshing the library never contacts a recognition service.

## Single-song recognition

Long-press a song and tap Find Cover. Search Apple Music by title and artist, or open Pinterest with a style such as Minimal or Vintage. For Pinterest, download an available image and return to Gallery in Groove. Adjust the square crop and tap Save changes. Search text goes to the selected service. Find Cover sends no audio and uses no AudD requests. Pinterest may require sign-in. Install Groove.apk over the existing permanent release.

Groove includes **Identify song** in the long-press menu. Choose **Send clip and identify** to send one WAV sample of up to 10 seconds to AudD. Groove selects the clip locally from the first 30 seconds. Groove may fetch up to four cover suggestions from Apple Music, Deezer and the Cover Art Archive. Tap a cover to select it. Dismissing a request ignores late results and cannot retract an upload already sent.

Compare the current song and suggestion, then select **Review in editor**. Uncheck **Use suggested cover** to keep the existing artwork. Only **Save changes** updates the local library. There is no background recognition.

Groove uses AudD’s public test token, limited to 10 requests per day. Access may run out.

## First launch

Install Groove.apk, then grant music and audio access. Android grants broad audio read permission. Groove filters MediaStore queries to the Music and Download folders on primary shared storage, including subfolders. It never modifies audio files. Unindexed files and protected downloads are unavailable.

Tap the moon or sun to change theme. Tap the artwork in the library to start a track. Tap the mini player for seeking, shuffle, repeat and favorites. Insights shows seven-day and 30-day charts, lifetime minutes and favorite tracks by listening time. Time is sampled every three seconds while playback is active. A crash can lose the latest interval. Counts use local MediaStore IDs and can change if your library is reindexed.

Use the three dots → Check for updates to query GitHub. Newer public releases with Groove.apk can be downloaded through Android Download Manager. Open the downloaded APK to confirm installation. No browser or GitHub sign-in is needed.

## Build

See [SIGNING.md](SIGNING.md) for production signing and certificate verification. For personal development use PREVIEW=1 with a separate development keystore. The Android workflow builds temporary preview artifacts. Use the signed GitHub release for daily listening.

## Checks

Run javac -d tests src/ClipRequest.java test/ClipRequestTest.java then java -cp tests in.xlrrr8.groove.ClipRequestTest. Run javac -d tests src/Paths.java test/PathsTest.java then java -cp tests in.xlrrr8.groove.PathsTest. Use node --check assets/ui.js. On a phone, verify access denial and grant, subfolder discovery, artwork, pause and seek, background playback, headphone disconnect, notification controls and a signed upgrade before relying on this preview.

Nunito is distributed under the SIL Open Font License in assets/OFL.txt.
