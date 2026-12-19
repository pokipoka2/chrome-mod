package app.gphone.patches.microg

import app.gphone.patches.microg.GmsCoreConstants.ACTIONS
import app.gphone.patches.microg.GmsCoreConstants.AUTHORITIES
import app.gphone.patches.microg.GmsCoreConstants.PERMISSIONS
import app.gphone.patches.packagename.changePackageNamePatch
import app.gphone.patches.shared.Constants.COMPATIBILITY_CHROME
import app.morphe.patcher.StringComparisonType
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.packageMetadata
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.replaceStrings
import app.morphe.patcher.patch.resourceXml
import app.morphe.patcher.patch.stringOption
import app.morphe.patcher.string
import app.morphe.patcher.util.returnEarly
import java.util.logging.Logger

/** Vendor prefix of the Morphe / ReVanced build of microG (GmsCore): `app.revanced.android.gms`. */
private const val VENDOR = "app.revanced"

/**
 * SHA-1 of the signing certificate of the original app, as hex. GmsCore answers signature checks with
 * it. Google's apps share one certificate; check yours with
 * `apksigner verify --print-certs original.apk` and change the option if it differs.
 */
private const val DEFAULT_SIGNATURE = "38918a453d07199354f8b19af05ec6562ced5788"

/**
 * Lets the patched app talk to microG (GmsCore, `app.revanced.android.gms`) instead of Google Play
 * services, so Google features can work without root under a different package name.
 *
 * This is the generic part of the "GmsCore support" patches of Morphe/ReVanced: GmsCore's
 * permissions, intent actions and authorities are renamed in code and manifest, the app is told to
 * look for GmsCore, and the Play services availability check of the library is bypassed.
 * App specific parts (push notification registration, extension checks) need fingerprints of the app
 * and are not included. The result is experimental.
 */
@Suppress("unused")
val microGSupportPatch = patch(
    name = "microG (GmsCore) support",
    description = "Experimental. Redirects Google Play services calls to microG / GmsCore so Google " +
            "features can work without root. Install GmsCore from Morphe Manager first. Chrome sync and " +
            "sign-in are not guaranteed to work.",
    default = false
) {
    compatibleWith(COMPATIBILITY_CHROME)

    dependsOn(changePackageNamePatch)

    val signature by stringOption(
        key = "signature",
        default = DEFAULT_SIGNATURE,
        title = "Original app signature (SHA-1)",
        description = "Hex SHA-1 of the original app's signing certificate.",
        required = true,
        validator = { it != null && Regex("[0-9a-fA-F]{40}").matches(it) }
    )

    execute {
        val original = packageMetadata.packageName
        val gmsCorePackage = "$VENDOR.android.gms"

        // 1. Play services availability check of the library (best effort: the fingerprints are
        //    resolved before any string is replaced, because they match on "com.google.android.gms").
        listOf(
            "availability check" to { GooglePlayUtilityFingerprint.method.returnEarly(0) },
            "service check" to { ServiceCheckFingerprint.method.returnEarly() }
        ).forEach { (name, bypass) ->
            try {
                bypass()
            } catch (e: PatchException) {
                Logger.getLogger("MicroGSupportPatch").warning(
                    "Play services $name not found in this version, skipped: ${e.message}"
                )
            }
        }

        // 2. Names of GmsCore permissions, actions and authorities used by the code.
        val exactReplacements = listOf(
            "com.google" to VENDOR,
            "com.google.android.gms" to gmsCorePackage
        ) + (PERMISSIONS + ACTIONS + AUTHORITIES).map { it to it.replace("com.google", VENDOR) }

        replaceStrings(exactReplacements.map { (source, target) -> string(source) to target })

        // Content URIs of GmsCore providers.
        val uriPrefixes = AUTHORITIES.map { it to "content://$it" }
        replaceStrings(string("content://", StringComparisonType.STARTS_WITH)) { _, _, value ->
            uriPrefixes.firstOrNull { (_, prefix) -> value.startsWith(prefix) }?.let { (authority, prefix) ->
                value.replace(prefix, "content://${authority.replace("com.google", VENDOR)}")
            }
        }

        // 3. Manifest: renamed GmsCore names, GmsCore visibility and the spoofing metadata.
        resourceXml("AndroidManifest.xml").use { manifest ->
            val gmsNames = PERMISSIONS + ACTIONS
            val c2dmRenames = mapOf(
                "com.google.android.c2dm" to "$VENDOR.android.c2dm",
                "com.google.android.libraries.photos.api.mars" to "$VENDOR.android.apps.photos.api.mars"
            )

            manifest.elements().toList().forEach { element ->
                element.attributeNames.forEach attributes@{ name ->
                    val value = element.attribute(name) ?: return@attributes
                    var replaced = if (value in gmsNames) value.replace("com.google", VENDOR) else value
                    c2dmRenames.forEach { (source, target) -> replaced = replaced.replace(source, target) }
                    if (replaced != value) element.setAttribute(name, replaced)
                }
            }

            // GmsCore must be visible to the app on Android 11+.
            val queries = manifest.elements("queries").firstOrNull() ?: manifest.root.appendChild("queries")
            queries.appendChild("package") { setAttribute("android:name", gmsCorePackage) }

            val application = manifest.elements("application").first()
            application.appendChild("meta-data") {
                setAttribute("android:name", "$gmsCorePackage.SPOOFED_PACKAGE_NAME")
                setAttribute("android:value", original)
            }
            application.appendChild("meta-data") {
                setAttribute("android:name", "$gmsCorePackage.SPOOFED_PACKAGE_SIGNATURE")
                setAttribute("android:value", signature ?: DEFAULT_SIGNATURE)
            }
            application.appendChild("meta-data") {
                setAttribute("android:name", "app.revanced.MICROG_PACKAGE_NAME")
                setAttribute("android:value", gmsCorePackage)
            }
        }
    }
}
