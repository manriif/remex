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

internal object Kotlinx {

    val fqn = FqName("kotlinx")

    object Coroutines {

        val fqn = Kotlinx.fqn.child(Name.identifier("coroutines"))

        object Flow {

            val fqn = Coroutines.fqn.child(Name.identifier("flow"))

            val flow = ClassId(fqn, Name.identifier("Flow"))
            val flowCollector = ClassId(fqn, Name.identifier("FlowCollector"))
            val streams = setOf(flow, flowCollector)
            val collect = Name.identifier("collect")

            /**
             * The hot flows, which live apart from their collectors.
             */
            val hot = setOf("StateFlow", "MutableStateFlow", "SharedFlow", "MutableSharedFlow")
                .mapTo(mutableSetOf()) { ClassId(fqn, Name.identifier(it)) }
        }
    }
}
