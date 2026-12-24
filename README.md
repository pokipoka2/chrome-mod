# 🌐🧩 Chrome Morphe patches

Morphe patches for **Google Chrome** (`com.android.chrome`): developer menu with `chrome://` shortcuts,
feature flag overrides, debugging, privacy and branding patches.

## ❓ About

| Patch | Default | What it does |
| --- | --- | --- |
| **Change package name** | on | Installs the patched app next to the original (required when Chrome is a system app): new name `com.android.chrome.mod` by default, providers and custom permissions renamed to avoid install conflicts. |
| **microG (GmsCore) support** | **off** | Experimental. Redirects Google Play services calls to microG / GmsCore (`app.revanced.android.gms`, install it from Morphe Manager): renamed permissions/actions/authorities, signature spoofing metadata, Play services check bypass. The app specific parts (push registration) are not included, so Chrome sign-in and sync are not guaranteed. |
| **Enable debugging** | on | Makes the app `debuggable` (`run-as`, `jdb`, Android Studio attach). |
| **Allow backup** | on | Enables Android backup for the app data. |
| **Developer menu** | on | Adds a *Chrome Dev Menu* launcher icon: shortcuts to `chrome://flags`, `version`, `inspect`, `net-export`, `gpu`..., Android developer options, app info, a log viewer, info copy, cache clearing and a feature flag editor. Also startable with `adb shell am start -n <package>/app.gphone.extension.DevMenuActivity`. |
| **Dev menu in Chrome menu** | on | Adds a *Dev menu* line to the three-dot menu (just above *Settings*) that opens the Chrome Dev Menu. **Written for Chrome 159.0.8154.109 only**: it hooks obfuscated classes (`tds`, `xyf`, `vh4`), so it needs new fingerprints (`chromemenu/Fingerprints.kt`) after a Chrome update. If a hook does not match, patching fails with a message naming it; if Chrome changed internally the menu stays normal and the cause goes to logcat (tag `GPhoneMenu`). Untested on a device. |
| **Feature flag overrides** | **off** | Hooks the Phenotype flag getter so you can force flags on or off from the dev menu (no root). **Needs a fingerprint check on your version**, see below. |
| **Custom theme** | on | Accent color (default teal `#00B8A9`) and optional AMOLED black dark theme. May have no visible effect if Chrome strips resource names. |
| **Disable analytics** | on | Turns off Firebase / Google Analytics / Crashlytics / Performance through the SDKs' manifest switches, sets consent defaults to denied, removes measurement components. Chrome's own metrics are native code and not affected. |
| **Remove ads** | on | Removes Google Mobile Ads SDK components if present. |
| **Remove advertising permissions** | on | Removes the advertising ID and Privacy Sandbox (Topics/Attribution) permissions; the list is editable. |
| **Custom app name** | off | Renames the launcher entries, to tell the patched app from the original. |

### ⚠️ Read before using

- **About extensions:** Chrome for Android does not support browser extensions and a patch cannot add
  them. Chromium forks that do (Kiwi, etc.) are separate apps.
- **Resource patches** (debugging, backup, dev menu, privacy, label) do not depend on the app version.
- **Feature flag overrides** is the only bytecode patch. Chrome is obfuscated: the flag class was
  identified in build `815410904` (it references `PhenotypeContextTestMode$FirstFlagReadHere`), the
  exact method is not verified. Check `patches/.../flags/Fingerprints.kt` in jadx if it does not apply.
  If it does not match, the patch stops with an explicit message and the rest is unaffected.
- **Installing:** Chrome is a *system app* on most phones. A re-signed APK cannot update it in place:
  either use a root/mount install or patch with a **different package name**, then uninstall the
  patched app to go back. Google sign-in and sync may not work on a re-signed build.
- This repository is not affiliated with Google. Use at your own risk, on your own device.

### How to use these patches

Click the button below, or manually add this repo url to Morphe Manager: https://github.com/pokipoka2/chrome-mod

<a href="https://morphe.software/add-source?github=pokipoka2/chrome-mod">
  <img src=".github/assets/add-to-morphe.svg" alt="Add to Morphe" height="48">
</a>

## 🩹 Patches list

<!-- PATCHES_START -->
> **[v1.1.0-dev.4](https://github.com/pokipoka2/chrome-mod/releases/tag/v1.1.0-dev.4)**&nbsp;&nbsp;&middot;&nbsp;&nbsp;`dev`&nbsp;&nbsp;&middot;&nbsp;&nbsp;**12 patches** across **1 app**&nbsp;&nbsp;&middot;&nbsp;&nbsp;[Full details](PATCHES.md)

| # | App | Patches | Version | Package |
|---|---|---|---|---|
| 1 | [**Chrome**](PATCHES.md#chrome-comandroidchrome) | 12 | — | [`com.android.chrome`](https://play.google.com/store/apps/details?id=com.android.chrome) |
<!-- PATCHES_END -->

### 🛠️ Building locally

- Run `./gradlew buildAndroid`
- The built patches .mpp file is found in `patches/build/libs/patches-*.mpp`
- Patch the mpp file using [Morphe-Desktop](https://github.com/MorpheApp/morphe-desktop)
  like any other patch bundle.

See the [Morphe documentation](https://github.com/MorpheApp/morphe-documentation) for more information.

## 📜 License

Google Phone Morphe patches are licensed under the [GNU General Public License v3.0](LICENSE)
