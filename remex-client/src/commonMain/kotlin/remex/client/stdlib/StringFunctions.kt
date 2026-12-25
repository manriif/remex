/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.client.stdlib

import remex.client.compiler.reference.chars
import remex.client.compiler.reference.impl
import remex.client.compiler.reference.lines
import remex.client.compiler.reference.split
import remex.client.dsl.BlockScope
import remex.client.stdlib.dsl.Drop
import remex.client.stdlib.dsl.Take
import remex.reference.ArrayReference
import remex.reference.BooleanReference
import remex.reference.CharReference
import remex.reference.IntReference
import remex.reference.ListReference
import remex.reference.StringReference

/**
 * The bodies of the string functions of the stdlib, like those of `kotlin.text`. Programs call them
 * through the stdlib API, like `text.Trim()`, which documents each function.
 */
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

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.splitByChars(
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

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.any(
        receiver: StringReference,
        predicate: BlockScope<Return>.(CharReference) -> BooleanReference
    ): BooleanReference = indexOfFirst(receiver, predicate) GreaterThanOrEqual Literal(0)

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.all(
        receiver: StringReference,
        predicate: BlockScope<Return>.(CharReference) -> BooleanReference
    ): BooleanReference = indexOfFirst(receiver) { predicate(it).Not() } LessThan Literal(0)

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.none(
        receiver: StringReference,
        predicate: BlockScope<Return>.(CharReference) -> BooleanReference
    ): BooleanReference = indexOfFirst(receiver, predicate) LessThan Literal(0)

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.count(
        receiver: StringReference,
        predicate: BlockScope<Return>.(CharReference) -> BooleanReference
    ): IntReference {
        var count by 0

        forEach(receiver) { If(predicate(it)) { count += Literal(1) } }
        return count
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.indexOfFirst(
        receiver: StringReference,
        predicate: BlockScope<Return>.(CharReference) -> BooleanReference
    ): IntReference {
        var found by -1

        For(Literal(0) ..< receiver.Length) { control, index ->
            If(predicate(receiver[index])) {
                found = index
                control.Break()
            }
        }

        return found
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.indexOfLast(
        receiver: StringReference,
        predicate: BlockScope<Return>.(CharReference) -> BooleanReference
    ): IntReference {
        var found by -1

        For((receiver.Length - Literal(1)) DownTo Literal(0)) { control, index ->
            If(predicate(receiver[index])) {
                found = index
                control.Break()
            }
        }

        return found
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.filter(
        receiver: StringReference,
        predicate: BlockScope<Return>.(CharReference) -> BooleanReference
    ): StringReference {
        var filtered by ""

        forEach(receiver) { If(predicate(it)) { filtered += it } }
        return filtered
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.filterNot(
        receiver: StringReference,
        predicate: BlockScope<Return>.(CharReference) -> BooleanReference
    ): StringReference = filter(receiver) { predicate(it).Not() }

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.takeWhile(
        receiver: StringReference,
        predicate: BlockScope<Return>.(CharReference) -> BooleanReference
    ): StringReference {
        var taken by receiver

        For(Literal(0) ..< receiver.Length) { control, index ->
            If(predicate(receiver[index]).Not()) {
                taken = receiver.Take(index)
                control.Break()
            }
        }

        return taken
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.dropWhile(
        receiver: StringReference,
        predicate: BlockScope<Return>.(CharReference) -> BooleanReference
    ): StringReference {
        var rest by ""

        For(Literal(0) ..< receiver.Length) { control, index ->
            If(predicate(receiver[index]).Not()) {
                rest = receiver.Drop(index)
                control.Break()
            }
        }

        return rest
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.forEach(
        receiver: StringReference,
        action: BlockScope<Return>.(CharReference) -> Unit
    ) {
        For(Literal(0) ..< receiver.Length) { _, index ->
            action(receiver[index])
        }
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.forEachIndexed(
        receiver: StringReference,
        action: BlockScope<Return>.(index: IntReference, value: CharReference) -> Unit
    ) {
        For(Literal(0) ..< receiver.Length) { _, index ->
            action(index, receiver[index])
        }
    }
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
