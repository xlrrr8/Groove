# Groove · Afterglow Sage

A personal Android music player for Android 10 or later. Java handles media, storage and playback. A bundled WebView renders the Sage interface offline with Nunito. Playback works offline. Update checks use GitHub. Song details and artwork come from local files and your manual edits.

## [Download the latest signed preview](https://github.com/xlrrr8/Groove/releases/latest/download/Groove.apk)

Swipe left or right on the cover or mini player to change tracks. Swipe down on the cover to minimize Now Playing and keep listening. The player background uses colors from the cover, with Sage as the fallback.

Open **Settings → Edit covers and song details** to edit a title, artist or album and choose artwork. You can apply a cover to every track with the same artist across albums. Groove stores these edits privately on the device. Restoring the original details affects only the selected track. Clearing app data or uninstalling removes your edits.

## Song options

Long-press a song to play it next, manage the queue, edit it, open its album or artist, see details or share the original file. Back retraces your steps and restores your search.

Use **Refresh library** in Settings to reload the local Android music index. Refreshing the library never contacts a recognition service.

## Single-song recognition prototype

This branch adds **Identify song** to the long-press menu. Choose **Send clip and identify** to send one WAV sample of up to 10 seconds to AudD. Groove selects the clip locally from the first 30 seconds. It may fetch suggested artwork from Apple. Dismissing a request ignores late results and cannot retract an upload already sent.

Compare the current song and suggestion, then select **Review in editor**. Uncheck **Use suggested cover** to keep the existing artwork. Only **Save changes** updates the local library. There is no background recognition.

This prototype uses AudD’s public test token, limited to 10 requests per day. Access may run out. The release link above points to the published version and does not install this branch.

## First launch

Install Groove.apk, then grant music and audio access. Android grants broad audio read permission. Groove filters MediaStore queries to the Music and Download folders on primary shared storage, including subfolders. It never modifies audio files. Unindexed files and protected downloads are unavailable.

Tap the moon or sun to change theme. Tap the artwork in the library to start a track. Tap the mini player for seeking, shuffle, repeat and favorites. Insights shows seven-day and 30-day charts, lifetime minutes and favorite tracks by listening time. Time is sampled every three seconds while playback is active. A crash can lose the latest interval. Counts use local MediaStore IDs and can change if your library is reindexed.

Use the three dots → Check for updates to query GitHub. Newer public releases with Groove.apk can be downloaded through Android Download Manager. Open the downloaded APK to confirm installation. No browser or GitHub sign-in is needed.

## Build

Install JDK 17, Android SDK platform 35, build tools 35.0.0 and zip. Set ANDROID_HOME. Set KEYSTORE to the path to your own keystore and KS_PASS to the password. Use the same password for the key and store. Never commit signing credentials.

Run PREVIEW=1 bash build.sh for a preview or bash build.sh for a release. Output is build/Groove.apk. The preview has a separate package name and does not transfer data to the release.

## GitHub Actions

Pushes to main build preview artifacts. Each CI preview uses a temporary signing key, so replacing an earlier CI preview may require uninstalling it and losing its local history. Use releases for daily use.

For releases, back up a permanent signing key securely. Add GROOVE_KEYSTORE_BASE64 (base64 of the keystore) and GROOVE_PASSWORD as Actions secrets. Increment versionCode and versionName in AndroidManifest.xml, update the displayed version in assets/ui.js and push a matching tag such as v0.1.0. The workflow checks the version, signs the APK and publishes a GitHub Release with repository visibility. Only tag trusted code.

## Checks

Run javac -d tests src/ClipRequest.java test/ClipRequestTest.java then java -cp tests in.xlrrr8.groove.ClipRequestTest. Run javac -d tests src/Paths.java test/PathsTest.java then java -cp tests in.xlrrr8.groove.PathsTest. Use node --check assets/ui.js. On a phone, verify access denial and grant, subfolder discovery, artwork, pause and seek, background playback, headphone disconnect, notification controls and a signed upgrade before relying on this preview.

Nunito is distributed under the SIL Open Font License in assets/OFL.txt.
