package app.gphone.patches.chromemenu

import app.morphe.patcher.Fingerprint
import com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction

/**
 * Fingerprints for the Chrome three-dot menu, written for Chrome 159.0.8154.109 (build 815410904).
 *
 * All class names below are obfuscated and are the names of THIS build. They are in the default
 * package, which jadx shows as `p000.` (so `p000.tds` is `Ltds;`). On another Chrome version they
 * change, and this patch must be re-checked with jadx (see README, "Chrome menu entry").
 *
 * How they were found in jadx:
 *  - `R.id.preferences_id` (= 0x7f010ac8) is used in 6 places. Among them:
 *      tds.S()  builds the "Settings" menu line: new wyf(px0.l(context, q, R.id.preferences_id, ...), 0)
 *      vh4.T2() handles the menu clicks:        if (i == R.id.preferences_id) { ... }
 *  - tds.e() builds the whole menu list: xyfVar.u(S()), then About / Help ...
 *    (xyf is the list model, wyf one line of it.)
 */

/** `R.id.preferences_id` of Chrome 159.0.8154.109. */
const val PREFERENCES_ID = 0x7f010ac8

/** tds.S(): returns the "Settings" menu line (wyf). Found by the constant it contains. */
object SettingsMenuItemFingerprint : Fingerprint(
    definingClass = "Ltds;",
    returnType = "Lwyf;",
    parameters = listOf(),
    custom = { method, _ ->
        method.implementation?.instructions?.any {
            it is NarrowLiteralInstruction && it.narrowLiteral == PREFERENCES_ID
        } == true
    }
)

/** xyf.u(item): adds one line to the menu list. */
object MenuListAddFingerprint : Fingerprint(
    definingClass = "Lxyf;",
    name = "u",
    custom = { method, _ -> method.parameterTypes.size == 1 }
)

/** vh4.T2(int id, boolean, Bundle, ohh): handles a click on a menu line. */
object MenuActionFingerprint : Fingerprint(
    definingClass = "Lvh4;",
    returnType = "Z",
    parameters = listOf("I", "Z", "Landroid/os/Bundle;", "Lohh;")
)
