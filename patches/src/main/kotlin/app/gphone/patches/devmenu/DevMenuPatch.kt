package app.gphone.patches.devmenu

import app.gphone.patches.shared.Constants.COMPATIBILITY_CHROME
import app.gphone.patches.shared.Constants.EXTENSION_FILE
import app.gphone.patches.shared.Constants.EXT_DEV_MENU_ACTIVITY_NAME
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceXml
import app.morphe.patcher.patch.stringOption

/**
 * Adds a developer menu as its own launcher icon ("Chrome Dev Menu").
 *
 * The activity lives in the extension (extensions/extension, DevMenuActivity.java) and builds its
 * UI in code, so no resources are needed and the patch works on any app version.
 * It can also be started with:
 *
 *     adb shell am start -n <package>/app.gphone.extension.DevMenuActivity
 */
@Suppress("unused")
val devMenuPatch = patch(
    name = "Developer menu",
    description = "Adds a 'Chrome Dev Menu' launcher icon: app info, shortcuts to Android developer " +
            "options and a feature flag editor (works with the 'Feature flag overrides' patch).",
    default = true
) {
    compatibleWith(COMPATIBILITY_CHROME)

    extendWith(EXTENSION_FILE)

    val menuLabel by stringOption(
        key = "menuLabel",
        default = "Chrome Dev Menu",
        title = "Launcher label",
        description = "Name shown under the developer menu icon."
    )

    execute {
        resourceXml("AndroidManifest.xml").use { manifest ->
            val application = manifest.elements("application").first()

            application.appendChild("activity") {
                setAttribute("android:name", EXT_DEV_MENU_ACTIVITY_NAME)
                setAttribute("android:exported", "true")
                setAttribute("android:label", menuLabel ?: "Chrome Dev Menu")
                setAttribute("android:taskAffinity", "app.gphone.devmenu")
                // Plain framework theme: the activity is not an AppCompat activity, so it must not
                // depend on the (AppCompat/Material3) theme of the browser.
                setAttribute("android:theme", "@android:style/Theme.DeviceDefault")

                appendChild("intent-filter") {
                    appendChild("action") {
                        setAttribute("android:name", "android.intent.action.MAIN")
                    }
                    appendChild("category") {
                        setAttribute("android:name", "android.intent.category.LAUNCHER")
                    }
                }
            }
        }
    }
}
