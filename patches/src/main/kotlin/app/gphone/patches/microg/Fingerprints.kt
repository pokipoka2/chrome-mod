package app.gphone.patches.microg

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.string
import com.android.tools.smali.dexlib2.AccessFlags

/**
 * `GooglePlayServicesUtil.isGooglePlayServicesAvailable(Context, int)` of the play-services-basement
 * library. It verifies the installed Play services (version and Google signature), which GmsCore can
 * not satisfy, so the patch makes it report "available" (0). The strings come from the library, which
 * is the same in every app that bundles it, so the fingerprint is stable even when the app is obfuscated.
 */
internal object GooglePlayUtilityFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "I",
    parameters = listOf("L", "I"),
    filters = listOf(
        string("MetadataValueReader"),
        string("This should never happen."),
        string("com.google.android.gms")
    )
)

/**
 * The method of the same library that shows the "Google Play Services not available" error.
 */
internal object ServiceCheckFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "V",
    parameters = listOf("L", "I"),
    strings = listOf("Google Play Services not available")
)
