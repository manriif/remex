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
package remex.adapter

import remex.annotation.RemexGeneratedApi
import remex.reference.SealedReference
import kotlin.reflect.KClass

/**
 * A class of a sealed hierarchy, which programs test values against. A sealed class covers the
 * cases below it, and a case covers only itself.
 *
 * Remex implements it on the companion of each class, or on the object of a case.
 *
 * @param M the type of the class
 */
public interface SealedType<out M> {

    /**
     * The cases that this class covers, in the order of their indexes, which follow each other.
     */
    @RemexGeneratedApi
    public val cases: List<SealedCase>
}

/**
 * A case of a sealed hierarchy, a concrete class or an object, which programs narrow a value to
 * and read as its twin.
 *
 * @param M the type of the case
 * @param T the type of its twin
 */
public interface SealedCaseType<out M, out T> : SealedType<M>

/**
 * A case of a sealed hierarchy, as its generated code describes it.
 *
 * @property index the index of the case among the cases of its hierarchy, numbered depth-first
 * with siblings by name
 * @property type the class of the case
 * @property adapter the adapter of the case, the companion of its class or the object itself
 */
@RemexGeneratedApi
public class SealedCase(
    public val index: Short,
    public val type: KClass<*>,
    public val adapter: ModelAdapter<*, *>
)

/**
 * Adapts a nullable sealed value, like an element of a `List<SqlValue?>`.
 *
 * It is one leaf, `null` for an absent value.
 *
 * @property type the adapter of the sealed class of the values, its companion
 */
@RemexGeneratedApi
public class NullableSealedAdapter<M : Any>(public val type: SealedAdapter<M>) :
    LeafAdapter<M?, SealedReference<M?>> {

    override fun LeafReader.read(): M? = with(type) { readNullable() }

    override fun LeafWriter.write(value: M?) {
        with(type) { writeNullable(value) }
    }

    // The nullable form of a nullable value is itself.
    override fun LeafReader.readNullable(): M? = read()

    override fun LeafWriter.writeNullable(value: M?) {
        write(value)
    }

    override fun Leaves.absent() {
        with(type) { absentNullable() }
    }

    override fun Leaves.absentNullable() {
        absent()
    }
}
