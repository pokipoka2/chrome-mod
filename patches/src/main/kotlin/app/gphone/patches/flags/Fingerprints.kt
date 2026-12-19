package app.gphone.patches.flags

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.opcode
import com.android.tools.smali.dexlib2.Opcode

/**
 * Finds the Phenotype flag getter: the method that returns the current value of a server side
 * feature flag (Boolean, Long, Double, String...) as an Object.
 *
 * !!! THIS IS THE ONLY FRAGILE PART OF THE REPOSITORY !!!
 *
 * Google Phone reads its feature flags through the Phenotype client library, which R8 obfuscates
 * differently on every release. This fingerprint is deliberately loose (library package prefix,
 * no parameters, returns Object, contains a return-object). It was written without access to a
 * specific APK, so verify it on the version you patch:
 *
 *  1. Open the APK in jadx and search for the string "Phenotype" or the package
 *     `com.google.android.libraries.phenotype`.
 *  2. Find the class that holds a flag name (String field) and a default value, and its `get()`
 *     style method returning Object.
 *  3. Adjust `definingClass`, `name`, `parameters` or add `strings`/`filters` below until the
 *     fingerprint matches exactly ONE method (see docs/2_2_1_fingerprinting.md in morphe-patcher).
 *
 * If the fingerprint cannot be matched, the patch fails with an explicit message and the
 * other patches of this repository are unaffected.
 */
object PhenotypeFlagGetterFingerprint : Fingerprint(
    // Starts-with comparison: any class of the Phenotype client library.
    definingClass = "Lcom/google/android/libraries/phenotype/client/",
    // Obfuscated name, so it is not declared. Instance method without parameters.
    isStatic = false,
    returnType = "Ljava/lang/Object;",
    parameters = listOf(),
    filters = listOf(
        opcode(Opcode.RETURN_OBJECT)
    )
)
