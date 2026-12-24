package app.gphone.patches.chromemenu

import app.gphone.patches.devmenu.devMenuPatch
import app.gphone.patches.shared.Constants.COMPATIBILITY_CHROME
import app.gphone.patches.shared.Constants.EXTENSION_FILE
import app.gphone.patches.shared.Constants.EXT_CHROME_MENU_HOOK
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceXml
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction

/**
 * Adds a "Dev menu" line to Chrome's three-dot menu, just above "Settings". Tapping it opens the
 * "Chrome Dev Menu" activity of the Developer menu patch.
 *
 * Three small hooks (see chromemenu/Fingerprints.kt for the Chrome 159 class names):
 *  1. tds.S()  remembers the "Settings" line it creates.
 *  2. xyf.u()  (adds a line to the list): when the "Settings" line is added, the extension first
 *              adds its own line, built the same way Chrome builds its lines.
 *  3. vh4.T2() (menu click handler): if the id is ours, open the dev menu and stop.
 *
 * All of the work is in the extension (ChromeMenuHook.java), the hooks only call it.
 * The title is a new string resource; if it cannot be added the line shows "Settings" text.
 */
@Suppress("unused")
val chromeMenuPatch = patch(
    name = "Dev menu in Chrome menu",
    description = "Adds a 'Dev menu' line to the three-dot menu that opens the Chrome Dev Menu. " +
            "Written for Chrome 159.0.8154.109; other versions need new fingerprints.",
    default = true
) {
    compatibleWith(COMPATIBILITY_CHROME)

    dependsOn(devMenuPatch)

    extendWith(EXTENSION_FILE)

    execute {
        // Title of the new line.
        try {
            resourceXml("res/values/strings.xml").use { strings ->
                strings.root.appendChild("string") {
                    setAttribute("name", "gphone_dev_menu_title")
                    text = "Dev menu"
                }
            }
        } catch (e: Exception) {
            println("WARNING: could not add the title string, the menu line will reuse another title: $e")
        }

        // 1. tds.S(): remember the Settings line.
        val settings = try {
            SettingsMenuItemFingerprint.method
        } catch (e: PatchException) {
            throw PatchException(
                "Could not find tds.S() (the Settings menu line). This patch is written for " +
                        "Chrome 159.0.8154.109. See chromemenu/Fingerprints.kt.", e
            )
        }
        if (settings.implementation!!.registerCount > 16) {
            throw PatchException("tds.S() uses more than 16 registers, so it is not the expected method.")
        }
        settings.implementation!!.instructions
            .withIndex()
            .filter { it.value.opcode == Opcode.RETURN_OBJECT }
            .map { it.index }
            .asReversed()
            .forEach { index ->
                val register = settings.getInstruction<OneRegisterInstruction>(index).registerA
                settings.addInstructions(
                    index,
                    "invoke-static { p0, v$register }, $EXT_CHROME_MENU_HOOK->" +
                            "markSettingsItem(Ljava/lang/Object;Ljava/lang/Object;)V"
                )
            }

        // 2. xyf.u(item): add our line right before the Settings line.
        val add = try {
            MenuListAddFingerprint.method
        } catch (e: PatchException) {
            throw PatchException(
                "Could not find xyf.u() (adds a line to the menu list). See chromemenu/Fingerprints.kt.", e
            )
        }
        add.addInstructions(
            0,
            "invoke-static/range { p0 .. p1 }, $EXT_CHROME_MENU_HOOK->" +
                    "onItemAdded(Ljava/lang/Object;Ljava/lang/Object;)V"
        )

        // 3. vh4.T2(): handle the click.
        val action = try {
            MenuActionFingerprint.method
        } catch (e: PatchException) {
            throw PatchException(
                "Could not find vh4.T2() (menu click handler). See chromemenu/Fingerprints.kt.", e
            )
        }
        // this + int + boolean + Bundle + ohh = 5 parameter registers; v0 must be a free local.
        if (action.implementation!!.registerCount <= 5) {
            throw PatchException("vh4.T2() has no free local register.")
        }
        action.addInstructions(
            0,
            """
                invoke-static/range { p0 .. p1 }, $EXT_CHROME_MENU_HOOK->handleAction(Ljava/lang/Object;I)Z
                move-result v0
                if-eqz v0, :gphone_continue
                return v0
                :gphone_continue
            """
        )
    }
}
