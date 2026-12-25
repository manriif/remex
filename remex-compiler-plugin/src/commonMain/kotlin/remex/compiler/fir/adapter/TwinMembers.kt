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
package remex.compiler.fir.adapter

import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name

internal class TwinFunction(
    val name: Name,
    val receiver: ConeKotlinType?,
    val returnType: ConeKotlinType,
    val parameters: Map<Name, ConeKotlinType> = emptyMap(),
)

/**
 * How a model field maps to a twin field. Anything but Mapped is reported by AdapterChecker.
 */
internal sealed interface TwinField {

    data class Mapped(val type: ConeKotlinType) : TwinField

    data object Unsupported : TwinField

    /**
     * A stream in a twin that cannot hold one.
     */
    data object Stream : TwinField

    /**
     * A StateFlow or a SharedFlow, which no twin holds.
     */
    data object HotFlow : TwinField

    /**
     * A case of a sealed model, which travels only as a value of its sealed class.
     */
    data class Case(val model: ClassId) : TwinField

    /**
     * A class that a model or a fault holds, without the model annotation.
     */
    data class Unannotated(val model: ClassId) : TwinField
}
