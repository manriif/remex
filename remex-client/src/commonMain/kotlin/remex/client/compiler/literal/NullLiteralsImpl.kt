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
package remex.client.compiler.literal

import remex.client.compiler.block.InstructionOperand.Companion.toOperand
import remex.client.compiler.reference.BuiltinType
import remex.client.compiler.reference.OptionalOperationsInternal
import remex.client.compiler.reference.OptionalReferenceImpl
import remex.client.compiler.reference.optional
import remex.client.dsl.literal.NullLiterals
import remex.internal.instruction.NullLiteralInstruction
import remex.reference.BooleanReference
import remex.reference.BuiltinReference
import remex.reference.OptionalReference
import remex.reference.StringReference

/**
 * Null itself has no shape. Exports write it as null leaves, layouts shape it like its field.
 * Where nothing shapes it, like the value of a Let whose transform always returns, it has no leaf,
 * and its operations give what Kotlin's null gives.
 */
internal object NullLiteralsImpl : NullLiterals, OptionalOperationsInternal<Any?> {

    fun <P : BuiltinReference<P>> of(type: BuiltinType<*, P>): OptionalReference<P> =
        OptionalReferenceImpl.of(type, NullLiteralInstruction.toOperand())

    override fun IsNull(): BooleanReference = Literals.Literal(true)

    override fun IsNotNull(): BooleanReference = Literals.Literal(false)

    override fun ToString(): StringReference = Literals.Literal("null")

    override fun Equals(other: OptionalReference<Any?>): BooleanReference = other.optional.IsNull()

    override fun NotEquals(other: OptionalReference<Any?>): BooleanReference =
        other.optional.IsNotNull()

    override fun OrElse(fallback: Any?): Any? = fallback

    override fun OrElse(fallback: OptionalReference<Any?>): OptionalReference<Any?> = fallback

    // A scope writes the throw of OrThrow on Null, since only it writes code.
    override fun OrThrow(): Nothing = error("OrThrow on Null is written by its scope")
}
