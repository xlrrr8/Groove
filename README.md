# Groove · Afterglow Sage

A personal Android music player for Android 10 or later. Java handles media, storage and playback. A bundled WebView renders the Sage interface offline with Nunito. Playback works offline. Update checks use GitHub. Smart metadata uses online services when you request a lookup or enable automatic identification.

## [Download the latest signed preview](https://github.com/xlrrr8/Groove/releases/latest/download/Groove.apk)

Swipe left or right on the cover or mini player to change tracks. Swipe down on the cover to minimize Now Playing and keep listening. The player background uses colors from the cover, with Sage as the fallback.

Open **Settings → Edit covers and song details** to edit a title, artist or album and choose artwork. You can apply a cover to every track with the same artist across albums. Groove stores these edits privately on the device. Restoring the original details affects only the selected track. Clearing app data or uninstalling removes your edits.

## Smart metadata and song options

Long-press a song to play it next, manage the queue, edit or identify it, open its album or artist, see details or share the original file. Back retraces your steps and restores your search.

Under **Settings → Smart metadata**, choose **Scan entire library** for existing songs. Turn on **Identify new songs** to check additions when Groove scans your library. Strong matches apply automatically during scans. Review uncertain suggestions before applying them. Manual changes have priority. Use **Undo changes** to remove automatic edits. The Wi-Fi only switch applies to metadata lookups and downloads.

MusicBrainz receives search terms such as titles and artists or recording IDs. For files with missing tags, open **Audio fingerprinting** to register an application and enter your AcoustID application and user keys. Keys stay in private app settings and are sent to AcoustID with the locally generated fingerprint and duration. Groove downloads artwork from the Cover Art Archive, Internet Archive or Deezer. Optional iTunes fallback sends title and artist searches to Apple for text suggestions. Use **Check saved keys** to check AcoustID credentials from your phone. AcoustID free access is for noncommercial use. Chromaprint classifier credits and license are in assets/Chromaprint.txt.

## AudD song recognition

In **Settings → Smart metadata**, turn on **Enable AudD recognition** and confirm audio uploads. Long-press a track and choose **Identify song → Recognize from audio**. When enabled, AudD can also run as a fallback in library scans, including automatic scans if you enable them. Groove sends up to 10 seconds of audio per request to AudD. You can turn off uploads in the same panel.

Groove caps AudD attempts at 10 per local day, including failed requests. Test access requires no account and availability may vary. A personal token is optional and your provider may charge for usage. Strong matches update in-app details and available artwork. Other results wait for review. Original files stay unchanged.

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

Run javac -d tests src/Paths.java test/PathsTest.java then java -cp tests in.xlrrr8.groove.PathsTest. Use node --check assets/ui.js. On a phone, verify access denial and grant, subfolder discovery, artwork, pause and seek, background playback, headphone disconnect, notification controls and a signed upgrade before relying on this preview.

Nunito is distributed under the SIL Open Font License in assets/OFL.txt.
