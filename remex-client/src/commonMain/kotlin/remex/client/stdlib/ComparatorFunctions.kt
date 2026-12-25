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

import remex.client.compiler.block.compareKeys
import remex.client.compiler.reference.ComparatorKey.Comparison
import remex.client.compiler.reference.ComparatorKey.Selector
import remex.client.compiler.reference.OptionalReferenceImpl
import remex.client.dsl.BlockScope
import remex.client.dsl.reference.ComparatorReference
import remex.reference.IntReference
import remex.reference.OptionalReference
import remex.reference.TypedReference

/**
 * The bodies of the comparators of the stdlib, like those of `kotlin.comparisons`, made of the keys
 * that their selectors give, or of their own comparisons. Programs call them through the stdlib
 * API, like `CompareBy { ... }`, which documents each function.
 */
public interface ComparatorFunctions : StdlibClientServiceInlines {

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.compareBy(
        selector: BlockScope<*>.(T) -> OptionalReference<TypedReference<Comparable<*>>>
    ): ComparatorReference<T> = ComparatorReference(listOf(Selector(selector, false)))

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.compareBy(
        selectors: Array<out BlockScope<*>.(T) -> OptionalReference<TypedReference<Comparable<*>>>>
    ): ComparatorReference<T> = ComparatorReference(selectors.map { Selector(it, false) })

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.compareByDescending(
        selector: BlockScope<*>.(T) -> OptionalReference<TypedReference<Comparable<*>>>
    ): ComparatorReference<T> = ComparatorReference(listOf(Selector(selector, true)))

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.thenBy(
        receiver: ComparatorReference<T>,
        selector: BlockScope<*>.(T) -> OptionalReference<TypedReference<Comparable<*>>>
    ): ComparatorReference<T> = ComparatorReference(receiver.keys + Selector(selector, false))

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.thenByDescending(
        receiver: ComparatorReference<T>,
        selector: BlockScope<*>.(T) -> OptionalReference<TypedReference<Comparable<*>>>
    ): ComparatorReference<T> = ComparatorReference(receiver.keys + Selector(selector, true))

    // Breaks the ties of the comparator with the other one.
    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.then(
        receiver: ComparatorReference<T>,
        comparator: ComparatorReference<T>
    ): ComparatorReference<T> = ComparatorReference(receiver.keys + comparator.keys)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.thenDescending(
        receiver: ComparatorReference<T>,
        comparator: ComparatorReference<T>
    ): ComparatorReference<T> =
        ComparatorReference(receiver.keys + comparator.keys.map { it.reversed() })

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.reversed(
        receiver: ComparatorReference<T>
    ): ComparatorReference<T> = ComparatorReference(receiver.keys.map { it.reversed() })

    // Each value is its own key, its own optional too.
    context(provider: StdlibClientService.Provider)
    override fun <Return, T : TypedReference<Comparable<*>>> BlockScope<Return>.naturalOrder():
        ComparatorReference<T> = ComparatorReference(listOf(Selector(ownKey(), false)))

    context(provider: StdlibClientService.Provider)
    override fun <Return, T : TypedReference<Comparable<*>>> BlockScope<Return>.reverseOrder():
        ComparatorReference<T> = ComparatorReference(listOf(Selector(ownKey(), true)))

    // Sorting with its own comparison compares the elements in the program.
    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.Comparator(
        comparison: BlockScope<*>.(T, T) -> IntReference
    ): ComparatorReference<T> = ComparatorReference(listOf(Comparison(comparison, false)))

    context(provider: StdlibClientService.Provider)
    override fun <Return, T : TypedReference<Comparable<*>>> BlockScope<Return>.compareValues(
        a: OptionalReference<T>,
        b: OptionalReference<T>
    ): IntReference = compareKeys(a, b)
}

private fun <T : TypedReference<Comparable<*>>> ownKey():
    BlockScope<*>.(T) -> OptionalReference<TypedReference<Comparable<*>>> =
    { OptionalReferenceImpl.present(it) }
