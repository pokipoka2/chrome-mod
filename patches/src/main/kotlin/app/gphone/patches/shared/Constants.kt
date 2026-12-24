package app.gphone.patches.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility

object Constants {
    const val CHROME_PACKAGE = "com.android.chrome"

    /**
     * Google Chrome (stable).
     *
     * If the release you download is an APK bundle instead of a plain APK, change
     * [ApkFileType.APK] to [ApkFileType.APKM] so Morphe Manager sends you to the right download page.
     */
    val COMPATIBILITY_CHROME = Compatibility(
        name = "Chrome",
        packageName = CHROME_PACKAGE,
        apkFileType = ApkFileType.APK,
        appIconColor = 0x4285F4,
        targets = listOf(
            // Any version, experimental. Resource patches (debugging, dev menu, privacy, labels) are
            // version independent. The bytecode patch (flag overrides) needs a fingerprint check
            // on each new version, see flags/Fingerprints.kt.
            AppTarget(
                version = null,
                isExperimental = true
            )
        )
    )

    /** Extension (precompiled DEX) shipped in the .mpp bundle. */
    const val EXTENSION_FILE = "extensions/extension.mpe"

    /** Smali type descriptors of the extension classes (see extensions/extension). */
    const val EXT_FLAG_OVERRIDES = "Lapp/gphone/extension/FlagOverrides;"
    const val EXT_CHROME_MENU_HOOK = "Lapp/gphone/extension/ChromeMenuHook;"
    const val EXT_DEV_MENU_ACTIVITY_NAME = "app.gphone.extension.DevMenuActivity"
}
