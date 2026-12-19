# 📞🧩 Google Phone Morphe patches

Morphe patches for **Google Phone** (`com.google.android.dialer`): developer menu, feature flag
overrides, debugging and a custom theme.

## ❓ About

| Patch | Default | What it does |
| --- | --- | --- |
| **Enable debugging** | on | Makes the app `debuggable` (`run-as`, `jdb`, Android Studio attach). |
| **Developer menu** | on | Adds a *Phone Dev Menu* launcher icon: app info, shortcuts to Android developer options / app info, feature flag editor. Also startable with `adb shell am start -n <package>/app.gphone.extension.DevMenuActivity`. |
| **Feature flag overrides** | **off** | Hooks the Phenotype flag getter so you can force hidden features / experiments on or off from the dev menu (no root). **Needs a fingerprint check on your version**, see below. |
| **Custom theme** | on | Accent color (default teal `#00B8A9`) and optional AMOLED black dark theme. Options: accent color, AMOLED, accent color-name regex. |
| **Allow backup** | on | Enables Android backup for the app data (settings, blocked numbers). |
| **Spoof device as Pixel** | **off** | Overwrites `Build.MODEL/BRAND/...` at startup (manifest provider, no fingerprint needed) to pass device checks of Pixel-only features. Region/account gated features stay locked. |
| **Disable analytics** | on | Turns off Firebase / Google Analytics / Crashlytics / Performance through the SDKs' manifest switches, sets consent defaults to denied, removes the measurement components. |
| **Remove ads** | on | Removes Google Mobile Ads SDK components if present. Google Phone has few real ads, server-driven in-app promos need a version specific bytecode patch. |
| **Remove advertising permissions** | on | Removes the advertising ID and Privacy Sandbox (Topics/Attribution) permissions; the list is editable. |
| **Custom app name** | off | Renames the launcher entries, to tell the patched app from the original. |

The patches and the extension (`extensions/extension`, plain Java merged into the app as a `.mpe`) are
written for the current Morphe patcher API (`app.morphe.patcher.*`).

### ⚠️ Read before using

- **Resource patches** (debugging, dev menu, theme) do not depend on the app version.
- **Feature flag overrides** is the only bytecode patch. Google Phone is obfuscated and I wrote
  `patches/.../flags/Fingerprints.kt` without a specific APK in hand. Open your APK in
  [jadx](https://github.com/skylot/jadx), follow the comment in that file and adjust the fingerprint
  until the patch applies. If it does not match, the patch stops with an explicit message and the
  rest is unaffected (leave it unchecked in Morphe Manager).
- **Installing**: on Pixels Google Phone is a *system app*. A re-signed APK cannot update it in place:
  either use Morphe's root/mount install, or patch with a **different package name** (then set the
  patched app as your default phone app) and uninstall the patched app to go back. Google-signed
  features that need the original signature (Play-verified call screening, some Assistant bits)
  can stop working.
- This repository is not affiliated with Google. Use at your own risk, on your own device.

### How to use these patches

Click the button below, or manually add this repo url to Morphe Manager: https://github.com/pokipoka2/chrome-mod

<a href="https://morphe.software/add-source?github=pokipoka2/chrome-mod">
  <img src=".github/assets/add-to-morphe.svg" alt="Add to Morphe" height="48">
</a>

## 🩹 Patches list

<!-- PATCHES_START -->
> **[v1.0.0](https://github.com/pokipoka2/chrome-mod/releases/tag/v1.0.0)**&nbsp;&nbsp;&middot;&nbsp;&nbsp;`main`&nbsp;&nbsp;&middot;&nbsp;&nbsp;**10 patches** across **1 app**&nbsp;&nbsp;&middot;&nbsp;&nbsp;[Full details](PATCHES.md)

| # | App | Patches | Version | Package |
|---|---|---|---|---|
| 1 | [**Google Phone**](PATCHES.md#google-phone-comgoogleandroiddialer) | 10 | — | [`com.google.android.dialer`](https://play.google.com/store/apps/details?id=com.google.android.dialer) |
<!-- PATCHES_END -->

### 🛠️ Building locally

- Run `./gradlew buildAndroid`
- The built patches .mpp file is found in `patches/build/libs/patches-*.mpp`
- Patch the mpp file using [Morphe-Desktop](https://github.com/MorpheApp/morphe-desktop)
  like any other patch bundle.

See the [Morphe documentation](https://github.com/MorpheApp/morphe-documentation) for more information.

## 📜 License

Google Phone Morphe patches are licensed under the [GNU General Public License v3.0](LICENSE)
