package app.gphone.patches.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility

object Constants {
    const val DIALER_PACKAGE = "com.google.android.dialer"

    /**
     * Google Phone (Dialer).
     *
     * IMPORTANT: Google ships Phone on APKMirror as a bundle (APKM) for most releases. If the
     * release you use is a plain APK, change [ApkFileType.APKM] to [ApkFileType.APK] so Morphe
     * Manager sends you to the right download page.
     */
    val COMPATIBILITY_DIALER = Compatibility(
        name = "Google Phone",
        packageName = DIALER_PACKAGE,
        apkFileType = ApkFileType.APKM,
        appIconColor = 0x1A73E8,
        targets = listOf(
            // Any version, experimental. Resource patches (debugging, dev menu, theme) are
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
    const val EXT_DEV_MENU_ACTIVITY_NAME = "app.gphone.extension.DevMenuActivity"
}
