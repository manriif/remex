package shuttle.client.stdlib

import shuttle.client.compiler.reference.chars
import shuttle.client.compiler.reference.impl
import shuttle.client.compiler.reference.lines
import shuttle.client.compiler.reference.split
import shuttle.client.dsl.BlockScope
import shuttle.reference.ArrayReference
import shuttle.reference.BooleanReference
import shuttle.reference.CharReference
import shuttle.reference.IntReference
import shuttle.reference.ListReference
import shuttle.reference.StringReference
import kotlin.jvm.JvmName

// The string functions of the stdlib, like those of kotlin.text, on the string instructions.
public interface StringFunctions : StdlibClientServiceInlines {

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.isEmpty(receiver: StringReference): BooleanReference =
        receiver.impl.IsEmpty()

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.isNotEmpty(
        receiver: StringReference
    ): BooleanReference = receiver.impl.IsNotEmpty()

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.contains(
        receiver: StringReference,
        other: StringReference,
        ignoreCase: BooleanReference?
    ): BooleanReference = caseOf(ignoreCase) { receiver.impl.Contains(other, it) }

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.startsWith(
        receiver: StringReference,
        prefix: StringReference,
        ignoreCase: BooleanReference?
    ): BooleanReference = caseOf(ignoreCase) { receiver.impl.StartsWith(prefix, it) }

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.endsWith(
        receiver: StringReference,
        suffix: StringReference,
        ignoreCase: BooleanReference?
    ): BooleanReference = caseOf(ignoreCase) { receiver.impl.EndsWith(suffix, it) }

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.split(
        receiver: StringReference,
        delimiters: ArrayReference<out StringReference>,
        ignoreCase: BooleanReference?,
        limit: IntReference?
    ): ListReference<StringReference> = receiver.split(
        delimiters = delimiters,
        ignoreCase = ignoreCase ?: Literal(false),
        limit = limit ?: Literal(0)
    )

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("splitByChars")
    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.split(
        receiver: StringReference,
        delimiters: ArrayReference<CharReference>,
        ignoreCase: BooleanReference?,
        limit: IntReference?
    ): ListReference<StringReference> = receiver.split(
        delimiters = delimiters,
        ignoreCase = ignoreCase ?: Literal(false),
        limit = limit ?: Literal(0)
    )

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.lines(
        receiver: StringReference
    ): ListReference<StringReference> = receiver.lines()

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.toList(
        receiver: StringReference
    ): ListReference<CharReference> = receiver.chars()
}

// The test of a string, which ignores the case when the program asks so as it runs. A program
// leaving ignoreCase out compares the case.
private fun BlockScope<*>.caseOf(
    ignoreCase: BooleanReference?,
    test: (ignoreCase: Boolean) -> BooleanReference
): BooleanReference {
    if (ignoreCase == null) {
        return test(false)
    }

    val tested by If(ignoreCase) { test(true) }.Else { test(false) }
    return tested
}
