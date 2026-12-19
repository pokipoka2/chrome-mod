package app.gphone.patches.debug

import app.gphone.patches.shared.Constants.COMPATIBILITY_DIALER
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceXml

/** Lets you back up the app's data (blocked numbers, settings) with `adb backup` or a backup app. */
@Suppress("unused")
val allowBackupPatch = patch(
    name = "Allow backup",
    description = "Enables Android backup for Google Phone so its data can be saved and restored " +
            "(useful before switching between the original and the patched app).",
    default = true
) {
    compatibleWith(COMPATIBILITY_DIALER)

    execute {
        resourceXml("AndroidManifest.xml").use { manifest ->
            manifest.elements("application").first().setAttribute("android:allowBackup", "true")
        }
    }
}
