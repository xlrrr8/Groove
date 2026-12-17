# Groove Android production signing

The production application ID is `in.xlrrr8.groove`. The first build is 0.1.18, version code 20. Earlier previews have independent storage. Leave them installed if you need their edits or history.

## Recovery

Back up Groove-release.p12 in two private locations. Store its password in a password manager. Keep both out of the source tree and release assets. The PKCS12 alias is `groove`. The store and key use the same password.

Certificate SHA-256
a7934500e457b1a3b3392da75b6e0812c21c5bc5a59149a561f9c7e7183382ce

## Release builds

Install JDK 17, Android platform 35, build tools 35.0.0 and zip. Set ANDROID_HOME and point KEYSTORE to the private .p12 file outside this project. Pass KS_PASS via a secret manager or a silent prompt. Run bash build.sh without PREVIEW. The script verifies the signing certificate. Keep the certificate pin and package name unchanged. Increment versionCode and versionName in AndroidManifest.xml and update assets/ui.js. Use a plain numeric version such as 0.1.19. Test builds use PREVIEW=1 and a separate developer key.

For GitHub Actions, the existing Android release workflow expects the private repository Actions secrets GROOVE_KEYSTORE_BASE64 (base64 of the .p12 bytes) and GROOVE_PASSWORD. Configure both securely before using the tag workflow. Do not use a CI preview artifact for a production release. Groove's updater expects a public, non-prerelease tag with a leading v and the asset Groove.apk.
