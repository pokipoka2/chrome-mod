package app.gphone.patches.flags

import app.gphone.patches.devmenu.devMenuPatch
import app.gphone.patches.shared.Constants.COMPATIBILITY_DIALER
import app.gphone.patches.shared.Constants.EXTENSION_FILE
import app.gphone.patches.shared.Constants.EXT_FLAG_OVERRIDES
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.patch
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction

/**
 * Routes every value returned by the Phenotype flag getter through
 * `FlagOverrides.intercept(flagObject, value)` (extension).
 *
 * The extension:
 *  - records the name of every flag that is read, so the dev menu can list them,
 *  - returns the user's override instead of the server value when one is set.
 *
 * Overrides are edited in "Phone Dev Menu" and stored in the app's own SharedPreferences,
 * no root needed. Restart the app (swipe it away) after changing a flag.
 */
@Suppress("unused")
val flagOverridesPatch = patch(
    name = "Feature flag overrides",
    description = "Lets you force Google Phone feature flags (hidden features, experiments) on or off " +
            "from the Developer menu. Needs a valid fingerprint for your Google Phone version.",
    // Not default: the fingerprint must be checked against the APK you patch.
    default = false
) {
    compatibleWith(COMPATIBILITY_DIALER)

    dependsOn(devMenuPatch)

    extendWith(EXTENSION_FILE)

    execute {
        val getter = try {
            PhenotypeFlagGetterFingerprint.method
        } catch (e: PatchException) {
            throw PatchException(
                "Could not find the Phenotype flag getter in this Google Phone version. " +
                        "Open flags/Fingerprints.kt and adjust PhenotypeFlagGetterFingerprint " +
                        "using jadx (see the comment in that file).",
                e
            )
        }

        // invoke-static (non range) can only address registers v0..v15, and p0 is the last register.
        if (getter.implementation!!.registerCount > 16) {
            throw PatchException(
                "The matched method uses more than 16 registers, so it is probably not the " +
                        "Phenotype flag getter. Adjust PhenotypeFlagGetterFingerprint."
            )
        }

        val returnIndices = getter.implementation!!.instructions
            .withIndex()
            .filter { it.value.opcode == Opcode.RETURN_OBJECT }
            .map { it.index }

        // Insert from the last return to the first so earlier indices stay valid.
        returnIndices.asReversed().forEach { index ->
            val register = getter.getInstruction<OneRegisterInstruction>(index).registerA

            getter.addInstructions(
                index,
                """
                    invoke-static { p0, v$register }, $EXT_FLAG_OVERRIDES->intercept(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;
                    move-result-object v$register
                """
            )
        }
    }
}
