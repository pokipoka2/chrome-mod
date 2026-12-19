package app.gphone.patches.privacy

import app.morphe.patcher.xml.ResourceXml

private val COMPONENT_TAGS = listOf("activity", "activity-alias", "service", "receiver", "provider")

/**
 * Removes every manifest component whose class name matches one of [patterns].
 * Library components keep their real class names in the manifest even when the app code is
 * obfuscated, so name based removal is stable across app versions.
 *
 * @return the names of the removed components, to show in the patch log.
 */
internal fun ResourceXml.removeComponents(patterns: List<Regex>): List<String> {
    val application = elements("application").firstOrNull() ?: return emptyList()
    val removed = mutableListOf<String>()

    COMPONENT_TAGS.forEach { tag ->
        application.children(tag).toList().forEach { component ->
            val name = component.attribute("android:name") ?: return@forEach
            if (patterns.any { it.matches(name) }) {
                component.remove()
                removed += name
            }
        }
    }
    return removed
}

/** Sets an application level `<meta-data>`, replacing an existing one with the same name. */
internal fun ResourceXml.setMetaData(name: String, value: String) {
    val application = elements("application").first()
    application.children("meta-data").toList()
        .filter { it.attribute("android:name") == name }
        .forEach { it.remove() }

    application.appendChild("meta-data") {
        setAttribute("android:name", name)
        setAttribute("android:value", value)
    }
}
