# Patches

> Generated from `patches-list.json` — **v1.0.0** (`main`) · **10 patches** across **1 app** · back to [README](README.md)

---

## Google Phone (com.google.android.dialer)

| Patch | Details |
|---|---|
| **Allow backup** | Enables Android backup for Google Phone so its data can be saved and restored (useful before switching between the original and the patched app). |
| **Custom app name** | Changes the name shown under the Phone icon (launcher) and in the app label.<br><sub>Options: App name</sub> |
| **Custom theme** | Changes the accent color and optionally uses a pure black (AMOLED) dark theme.<br><sub>Options: Accent color, AMOLED black dark theme, Accent color names</sub> |
| **Developer menu** | Adds a 'Phone Dev Menu' launcher icon: app info, shortcuts to Android developer options and a feature flag editor (works with the 'Feature flag overrides' patch).<br><sub>Options: Launcher label</sub> |
| **Disable analytics** | Turns off Firebase / Google Analytics / Crashlytics / Performance collection and removes the measurement components. Consent defaults are set to denied.<br><sub>Options: Extra components to remove</sub> |
| **Enable debugging** | Makes Google Phone debuggable (run-as, jdb, Android Studio attach). Can make the app slightly slower. |
| **Feature flag overrides** | Lets you force Google Phone feature flags (hidden features, experiments) on or off from the Developer menu. Needs a valid fingerprint for your Google Phone version. |
| **Remove ads** | Removes the Google Mobile Ads SDK components from the app (no effect if the build does not contain them). |
| **Remove advertising permissions** | Removes the advertising ID and Privacy Sandbox (Topics/Attribution) permissions. You can add any other permission to remove in the option.<br><sub>Options: Permissions to remove</sub> |
| **Spoof device as Pixel** | Makes Google Phone think it runs on a Pixel, to pass device checks of Pixel-only features. Some features are also gated by region/account and stay locked.<br><sub>Options: Manufacturer, Brand, Model, +3 more</sub> |

---
