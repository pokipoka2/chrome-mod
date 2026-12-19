package app.gphone.patches.packagename

import app.gphone.patches.shared.Constants.COMPATIBILITY_CHROME
import app.morphe.patcher.patch.Option
import app.morphe.patcher.patch.booleanOption
import app.morphe.patcher.patch.packageMetadata
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceXml
import app.morphe.patcher.patch.stringOption

/** Package name used when the option is not changed. */
const val DEFAULT_NEW_PACKAGE_NAME = "com.android.chrome.mod"

/**
 * Android package name rules: at least two segments separated by dots, each one starting with a
 * letter and containing only letters, digits and underscores.
 */
private val VALID_PACKAGE_NAME = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+$")

private lateinit var packageNameOption: Option<String>

/** The package name the patched app will have. Other patches read it to stay consistent. */
fun newPackageName(): String = packageNameOption.value ?: DEFAULT_NEW_PACKAGE_NAME

/**
 * Chrome is a system app on most phones: Android refuses to replace it with a re-signed build, so the
 * patched app has to be installed next to it under another package name. Providers and custom
 * permissions are renamed as well, otherwise the install fails with a conflict with the original app.
 */
@Suppress("unused")
val changePackageNamePatch = patch(
    name = "Change package name",
    description = "Installs the patched app next to the original one by changing its package name " +
            "(required when the original is a system app). Providers and custom permissions are " +
            "renamed too. The original app's data is not shared, and Google sign-in needs the " +
            "'microG (GmsCore) support' patch.",
    default = true
) {
    compatibleWith(COMPATIBILITY_CHROME)

    packageNameOption = stringOption(
        key = "packageName",
        default = DEFAULT_NEW_PACKAGE_NAME,
        title = "Package name",
        description = "New package name, for example com.android.chrome.mod. " +
                "Each patched copy needs its own name.",
        required = true,
        validator = { it != null && VALID_PACKAGE_NAME.matches(it) }
    )

    val updatePermissions by booleanOption(
        key = "updatePermissions",
        default = true,
        title = "Rename custom permissions",
        description = "Prevents install conflicts with the original app."
    )

    val updateProviders by booleanOption(
        key = "updateProviders",
        default = true,
        title = "Rename content providers",
        description = "Prevents install conflicts with the original app."
    )

    // Runs after the other patches, which still see the original package name while they work.
    finalize {
        val original = packageMetadata.packageName
        val renamed = newPackageName()
        if (renamed == original) return@finalize

        val authorityStringResources = mutableSetOf<String>()

        resourceXml("AndroidManifest.xml").use { manifest ->
            manifest.root.setAttribute("package", renamed)

            if (updatePermissions == true) {
                val usedPermissions = manifest.elements("uses-permission").toList()

                manifest.elements("permission").toList().forEach { permission ->
                    val oldName = permission.attribute("android:name") ?: return@forEach
                    if (oldName.startsWith('.')) return@forEach

                    val newName = if (oldName.startsWith("$original.")) {
                        renamed + oldName.removePrefix(original)
                    } else {
                        "${renamed}_$oldName"
                    }
                    permission.setAttribute("android:name", newName)

                    usedPermissions
                        .filter { it.attribute("android:name") == oldName }
                        .forEach { it.setAttribute("android:name", newName) }
                }
            }

            if (updateProviders == true) {
                manifest.elements("provider").toList().forEach { provider ->
                    val authorities = provider.attribute("android:authorities") ?: return@forEach
                    val renamedAuthorities = authorities.split(';').map { authority ->
                        when {
                            authority.startsWith("$original.") -> renamed + authority.removePrefix(original)
                            authority.startsWith('@') -> {
                                authorityStringResources += authority.removePrefix("@string/")
                                authority
                            }
                            else -> "${renamed}_$authority"
                        }
                    }
                    provider.setAttribute("android:authorities", renamedAuthorities.joinToString(";"))
                }
            }
        }

        // Authorities declared as string resources.
        if (authorityStringResources.isNotEmpty()) {
            resourceXml("res/values/strings.xml").use { strings ->
                authorityStringResources.forEach { name ->
                    val entry = strings.resourceOrNull(name) ?: return@forEach
                    val authority = entry.text
                    if (authority.isEmpty()) return@forEach

                    entry.text = if (authority.startsWith("$original.")) {
                        renamed + authority.removePrefix(original)
                    } else {
                        "${renamed}_$authority"
                    }
                }
            }
        }
    }
}
