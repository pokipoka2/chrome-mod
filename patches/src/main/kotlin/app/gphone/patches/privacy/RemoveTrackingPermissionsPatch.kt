package app.gphone.patches.privacy

import app.gphone.patches.shared.Constants.COMPATIBILITY_CHROME
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceXml
import app.morphe.patcher.patch.stringOption

private const val DEFAULT_PERMISSIONS = "com.google.android.gms.permission.AD_ID," +
        "android.permission.ACCESS_ADSERVICES_AD_ID," +
        "android.permission.ACCESS_ADSERVICES_ATTRIBUTION," +
        "android.permission.ACCESS_ADSERVICES_TOPICS"

/** Removes `<uses-permission>` entries. Default: advertising ID and Privacy Sandbox ad permissions. */
@Suppress("unused")
val removeTrackingPermissionsPatch = patch(
    name = "Remove advertising permissions",
    description = "Removes the advertising ID and Privacy Sandbox (Topics/Attribution) permissions. " +
            "You can add any other permission to remove in the option.",
    default = true
) {
    compatibleWith(COMPATIBILITY_CHROME)

    val permissions by stringOption(
        key = "permissions",
        default = DEFAULT_PERMISSIONS,
        title = "Permissions to remove",
        description = "Comma separated permission names. Do not remove permissions the browser needs " +
                "(camera, microphone, location...), the app would stop working."
    )

    execute {
        val toRemove = (permissions ?: DEFAULT_PERMISSIONS).split(",").map { it.trim() }
            .filter { it.isNotEmpty() }.toSet()

        resourceXml("AndroidManifest.xml").use { manifest ->
            manifest.elements("uses-permission").toList()
                .filter { it.attribute("android:name") in toRemove }
                .forEach { it.remove() }
        }
    }
}
