package app.gphone.patches.privacy

import app.gphone.patches.shared.Constants.COMPATIBILITY_DIALER
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceXml
import app.morphe.patcher.patch.stringOption

/**
 * Turns off Google analytics collection through the documented manifest switches of the Firebase /
 * Google Analytics SDKs, and removes the measurement components. This does not touch the app's own
 * (first party) logging, which is not reachable without bytecode patches for a specific version.
 */
@Suppress("unused")
val disableAnalyticsPatch = patch(
    name = "Disable analytics",
    description = "Turns off Firebase / Google Analytics / Crashlytics / Performance collection and " +
            "removes the measurement components. Consent defaults are set to denied.",
    default = true
) {
    compatibleWith(COMPATIBILITY_DIALER)

    val extraPatterns by stringOption(
        key = "extraComponentRegex",
        default = null,
        title = "Extra components to remove",
        description = "Optional. Comma separated regexes matched against full class names of " +
                "manifest components (services, receivers, providers, activities)."
    )

    execute {
        val patterns = mutableListOf(
            Regex("com\\.google\\.android\\.gms\\.measurement\\..*"),
            Regex("com\\.google\\.firebase\\.analytics\\..*"),
            Regex("com\\.google\\.android\\.gms\\.analytics\\..*")
        )
        extraPatterns?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }
            ?.forEach { patterns += Regex(it) }

        resourceXml("AndroidManifest.xml").use { manifest ->
            mapOf(
                "firebase_analytics_collection_enabled" to "false",
                "firebase_analytics_collection_deactivated" to "true",
                "firebase_crashlytics_collection_enabled" to "false",
                "firebase_performance_collection_enabled" to "false",
                "firebase_performance_collection_deactivated" to "true",
                "google_analytics_adid_collection_enabled" to "false",
                "google_analytics_ssaid_collection_enabled" to "false",
                "google_analytics_automatic_screen_reporting_enabled" to "false",
                "google_analytics_default_allow_ad_storage" to "false",
                "google_analytics_default_allow_analytics_storage" to "false",
                "google_analytics_default_allow_ad_user_data" to "false",
                "google_analytics_default_allow_ad_personalization_signals" to "false"
            ).forEach { (name, value) -> manifest.setMetaData(name, value) }

            manifest.removeComponents(patterns)
        }
    }
}
