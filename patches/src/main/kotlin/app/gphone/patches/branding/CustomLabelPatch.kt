package app.gphone.patches.branding

import app.gphone.patches.shared.Constants.COMPATIBILITY_CHROME
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceXml
import app.morphe.patcher.patch.stringOption

/** Renames the launcher entries of the app, to tell the patched app from the original. */
@Suppress("unused")
val customLabelPatch = patch(
    name = "Custom app name",
    description = "Changes the name shown under the Chrome icon (launcher) and in the app label.",
    default = false
) {
    compatibleWith(COMPATIBILITY_CHROME)

    val appName by stringOption(
        key = "appName",
        default = "Chrome Mod",
        title = "App name",
        description = "The name to display.",
        required = true
    )

    execute {
        val name = appName ?: "Chrome Mod"

        resourceXml("AndroidManifest.xml").use { manifest ->
            val application = manifest.elements("application").first()
            application.setAttribute("android:label", name)

            // Launcher activities (and aliases) have their own label, which wins over the app label.
            (application.children("activity") + application.children("activity-alias"))
                .filter { entry ->
                    entry.children("intent-filter").any { filter ->
                        filter.children("category").any {
                            it.attribute("android:name") == "android.intent.category.LAUNCHER"
                        }
                    } && entry.attribute("android:name")?.startsWith("app.gphone.") != true
                }
                .forEach { it.setAttribute("android:label", name) }
        }
    }
}
