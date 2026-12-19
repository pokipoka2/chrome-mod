package app.gphone.patches.debug

import app.gphone.patches.shared.Constants.COMPATIBILITY_CHROME
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceXml

/**
 * Marks the app as debuggable, so it can be inspected with `adb`, Android Studio, `run-as`,
 * `jdwp` and Chrome/Perfetto tooling.
 */
@Suppress("unused")
val enableDebuggingPatch = patch(
    name = "Enable debugging",
    description = "Makes Chrome debuggable (run-as, jdb, Android Studio attach). " +
            "Can make the app slightly slower.",
    default = true
) {
    compatibleWith(COMPATIBILITY_CHROME)

    execute {
        resourceXml("AndroidManifest.xml").use { manifest ->
            manifest.elements("application").first().setAttribute("android:debuggable", "true")
        }
    }
}
