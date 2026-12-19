package app.gphone.patches.flags

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.opcode
import com.android.tools.smali.dexlib2.Opcode

/**
 * Finds the Phenotype flag getter: the method that returns the current value of a server side
 * feature flag (Boolean, Long, Double, String...) as an Object.
 *
 * What is known (from decompiling Chrome build 815410904): the flag class is
 * obfuscated into the default package (`p000.xyz`), BUT it references the library class
 * `com.google.android.libraries.phenotype.client.PhenotypeContextTestMode$FirstFlagReadHere`,
 * which keeps its name. So the fingerprint looks for a class that has a static field of that type
 * and, in it, an instance method without parameters that returns Object.
 *
 * !!! Only the flag class is confirmed on Chrome (p000.nwk in build 815410904), the method is not !!!
 * If it fails or hooks the wrong method:
 *  1. In jadx, text-search `FirstFlagReadHere` (Code) and open the class that uses it.
 *  2. Look at its methods returning Object with no parameters. The right one reads the flag
 *     name field and a default value. If several methods look alike, add a `name = "..."`
 *     (the obfuscated name you see) to the fingerprint.
 *  3. Rebuild. The patch is off by default and fails with a clear message when nothing matches.
 */
object PhenotypeFlagGetterFingerprint : Fingerprint(
    isStatic = false,
    returnType = "Ljava/lang/Object;",
    parameters = listOf(),
    filters = listOf(
        opcode(Opcode.RETURN_OBJECT)
    ),
    custom = { _, classDef ->
        classDef.staticFields.any {
            it.type == "Lcom/google/android/libraries/phenotype/client/" +
                    "PhenotypeContextTestMode\$FirstFlagReadHere;"
        }
    }
)
