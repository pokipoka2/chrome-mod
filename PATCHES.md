# Patches

> Generated from `patches-list.json` — **v1.1.0-dev.4** (`dev`) · **12 patches** across **1 app** · back to [README](README.md)

---

## Chrome (com.android.chrome)

| Patch | Details |
|---|---|
| **Allow backup** | Enables Android backup for Chrome so its data can be saved and restored (useful before switching between the original and the patched app). |
| **Change package name** | Installs the patched app next to the original one by changing its package name (required when the original is a system app). Providers and custom permissions are renamed too. The original app's data is not shared, and Google sign-in needs the 'microG (GmsCore) support' patch.<br><sub>Options: Package name, Rename custom permissions, Rename content providers</sub> |
| **Custom app name** | Changes the name shown under the Chrome icon (launcher) and in the app label.<br><sub>Options: App name</sub> |
| **Custom theme** | Changes the accent color and optionally uses a pure black (AMOLED) dark theme.<br><sub>Options: Accent color, AMOLED black dark theme, Accent color names</sub> |
| **Dev menu in Chrome menu** | Adds a 'Dev menu' line to the three-dot menu that opens the Chrome Dev Menu. Written for Chrome 159.0.8154.109; other versions need new fingerprints. |
| **Developer menu** | Adds a 'Chrome Dev Menu' launcher icon: app info, shortcuts to Android developer options and a feature flag editor (works with the 'Feature flag overrides' patch).<br><sub>Options: Launcher label</sub> |
| **Disable analytics** | Turns off Firebase / Google Analytics / Crashlytics / Performance collection and removes the measurement components. Consent defaults are set to denied.<br><sub>Options: Extra components to remove</sub> |
| **Enable debugging** | Makes Chrome debuggable (run-as, jdb, Android Studio attach). Can make the app slightly slower. |
| **Feature flag overrides** | Lets you force Chrome feature flags (hidden features, experiments) on or off from the Developer menu. Needs a valid fingerprint for your Chrome version. |
| **Remove ads** | Removes the Google Mobile Ads SDK components from the app (no effect if the build does not contain them). |
| **Remove advertising permissions** | Removes the advertising ID and Privacy Sandbox (Topics/Attribution) permissions. You can add any other permission to remove in the option.<br><sub>Options: Permissions to remove</sub> |
| **microG (GmsCore) support** | Experimental. Redirects Google Play services calls to microG / GmsCore so Google features can work without root. Install GmsCore from Morphe Manager first. Chrome sync and sign-in are not guaranteed to work.<br><sub>Options: Original app signature (SHA-1)</sub> |

---
