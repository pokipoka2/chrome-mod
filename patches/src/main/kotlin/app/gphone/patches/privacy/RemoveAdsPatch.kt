package app.gphone.patches.privacy

import app.gphone.patches.shared.Constants.COMPATIBILITY_DIALER
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceXml

/**
 * Google Phone shows few real ads. This removes the Google Mobile Ads SDK components in case the
 * build contains them (AdActivity, MobileAdsInitProvider...). In-app promotions of Google services
 * are server driven and live in obfuscated code, they need a version specific bytecode patch.
 */
@Suppress("unused")
val removeAdsPatch = patch(
    name = "Remove ads",
    description = "Removes the Google Mobile Ads SDK components from the app (no effect if the build " +
            "does not contain them).",
    default = true
) {
    compatibleWith(COMPATIBILITY_DIALER)

    execute {
        resourceXml("AndroidManifest.xml").use { manifest ->
            manifest.removeComponents(listOf(Regex("com\\.google\\.android\\.gms\\.ads\\..*")))
        }
    }
}
