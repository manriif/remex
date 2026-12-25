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
package remex.compiler

import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds

internal val KotlinBuiltins = listOf(
    StandardClassIds.Boolean,
    StandardClassIds.Byte,
    StandardClassIds.Short,
    StandardClassIds.Int,
    StandardClassIds.Long,
    StandardClassIds.Float,
    StandardClassIds.Double,
    StandardClassIds.Char,
    StandardClassIds.String,
    StandardClassIds.primitiveArrayTypeByElementType.getValue(StandardClassIds.Byte),
)

/**
 * The primitive arrays but ByteArray, a builtin, each with the builtin of its elements. Each is
 * an array of references, like Array<Int>.
 */
internal val KotlinPrimitiveArrays: Map<ClassId, ClassId> = listOf(
    StandardClassIds.Boolean,
    StandardClassIds.Short,
    StandardClassIds.Int,
    StandardClassIds.Long,
    StandardClassIds.Float,
    StandardClassIds.Double,
    StandardClassIds.Char
).associateBy { StandardClassIds.primitiveArrayTypeByElementType.getValue(it) }

/**
 * An existing model keeps its collections. Each travels whole, as the list of its elements.
 */
internal val KotlinCollections = setOf(
    StandardClassIds.List,
    StandardClassIds.Set,
    StandardClassIds.Array
) + KotlinPrimitiveArrays.keys

/**
 * Kotlin's Pair and Triple, which travel as the leaves of their parts, like a model.
 */
internal val KotlinPair = ClassId(StandardClassIds.BASE_KOTLIN_PACKAGE, Name.identifier("Pair"))

internal val KotlinTriple =
    ClassId(StandardClassIds.BASE_KOTLIN_PACKAGE, Name.identifier("Triple"))

/**
 * What closes on the server: Kotlin's AutoCloseable, which is an alias of Java's on the JVM,
 * where a supertype shows as the class it expands to, and the suspending one of Remex.
 */
internal val Closeables = setOf(
    ClassId(StandardClassIds.BASE_KOTLIN_PACKAGE, Name.identifier("AutoCloseable")),
    ClassId(FqName("java.lang"), Name.identifier("AutoCloseable")),
    Remex.Server.suspendCloseable
)

internal val KotlinTuples = mapOf(
    KotlinPair to Remex.Reference.pair,
    KotlinTriple to Remex.Reference.triple
)
