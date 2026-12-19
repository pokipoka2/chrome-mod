package app.gphone.patches.spoof

import app.gphone.patches.shared.Constants.COMPATIBILITY_DIALER
import app.gphone.patches.shared.Constants.EXTENSION_FILE
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceXml
import app.morphe.patcher.patch.stringOption

private const val PROVIDER_NAME = "app.gphone.extension.DeviceSpoofProvider"

/**
 * Makes Google Phone see a Pixel. Some dialer features (Call Screen, Direct My Call, Clear Calling,
 * call recording...) are gated on the device. Many are ALSO gated server side by region or account,
 * so this does not unlock everything. It only removes the device check.
 *
 * Implemented as a ContentProvider declared in the manifest: it is created before the app and
 * overwrites android.os.Build fields with the values stored as <meta-data>.
 */
@Suppress("unused")
val spoofDevicePatch = patch(
    name = "Spoof device as Pixel",
    description = "Makes Google Phone think it runs on a Pixel, to pass device checks of Pixel-only " +
            "features. Some features are also gated by region/account and stay locked.",
    default = false
) {
    compatibleWith(COMPATIBILITY_DIALER)

    extendWith(EXTENSION_FILE)

    val manufacturer by stringOption(key = "manufacturer", default = "Google", title = "Manufacturer", description = "Build.MANUFACTURER")
    val brand by stringOption(key = "brand", default = "google", title = "Brand", description = "Build.BRAND")
    val model by stringOption(key = "model", default = "Pixel 9 Pro", title = "Model", description = "Build.MODEL")
    val device by stringOption(key = "device", default = "caiman", title = "Device codename", description = "Build.DEVICE")
    val product by stringOption(key = "product", default = "caiman", title = "Product", description = "Build.PRODUCT")
    val fingerprint by stringOption(
        key = "fingerprint",
        default = null,
        title = "Build fingerprint",
        description = "Leave empty (recommended). Changing it can break Play Integrity and updates."
    )

    execute {
        val values = mapOf(
            "manufacturer" to manufacturer,
            "brand" to brand,
            "model" to model,
            "device" to device,
            "product" to product,
            "fingerprint" to fingerprint
        ).filterValues { !it.isNullOrBlank() }

        resourceXml("AndroidManifest.xml").use { manifest ->
            manifest.elements("application").first().appendChild("provider") {
                setAttribute("android:name", PROVIDER_NAME)
                setAttribute("android:authorities", "app.gphone.devicespoof")
                setAttribute("android:exported", "false")
                setAttribute("android:initOrder", "2147483647")

                values.forEach { (key, value) ->
                    appendChild("meta-data") {
                        setAttribute("android:name", "gphone.spoof.$key")
                        setAttribute("android:value", value!!)
                    }
                }
            }
        }
    }
}
