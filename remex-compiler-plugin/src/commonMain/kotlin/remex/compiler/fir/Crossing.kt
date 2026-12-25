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
package remex.compiler.fir

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.StandardClassIds
import remex.compiler.Kotlinx
import remex.compiler.Remex

/**
 * What a model may hold that only some places take.
 *
 * @property text how a diagnostic names it
 * @property reason why a place refuses it
 */
internal enum class Restricted(val text: String, val reason: String) {

    Flow("a Flow", "A function gives a flow only as its own result, declared Flow<T>."),

    FlowCollector(
        text = "a FlowCollector",
        reason = "Only an input holds a FlowCollector, which a program emits into."
    ),

    Callback("a callback", "Only an input holds a callback of the client."),
    ServerHandle("a server handle", "A server handle never leaves the server.")
}

/**
 * Where a value crosses. One model fits every place, so each place checks what the values that
 * it takes hold, at any depth.
 */
internal enum class Crossing(private vararg val refused: Restricted) {

    /**
     * From a function to its program: a result, an element of its flow or a value of a lambda.
     */
    FunctionResult(Flow, FlowCollector, Callback),

    /**
     * From the client to a program.
     */
    ProgramInput(ServerHandle),

    /**
     * From a program to the client.
     */
    ProgramOutput(FlowCollector, Callback, ServerHandle),

    /**
     * Between the server and the client, both ways, as plain data: what a callback of the client
     * takes and gives, a fault, the transfer of a composite, and a value of a type parameter of a
     * generic function.
     */
    Data(Flow, FlowCollector, Callback, ServerHandle);

    /**
     * What a value of the type holds that this crossing refuses, or null.
     */
    fun refuses(type: ConeKotlinType, session: FirSession): Restricted? =
        refuses(type.heldTypes(session))

    /**
     * What the held types have that this crossing refuses, or null. What a callback takes and
     * gives is left out, since the model that declares the callback checks it.
     */
    fun refuses(held: List<HeldType>): Restricted? =
        held.filter { type -> type.holders.none { it.isFunction } }
            .firstNotNullOfOrNull { type -> type.classId.restricted?.takeIf { it in refused } }
}

/**
 * What the type is that a collection never holds as an element, or null. An element crosses with
 * its collection, while a flow, a flow collector or a callback crosses apart.
 */
internal val ConeKotlinType.refusedElement: Restricted?
    get() = classId?.restricted?.takeIf { it != ServerHandle }

private val ClassId.restricted: Restricted?
    get() = when {
        this == Kotlinx.Coroutines.Flow.flow -> Flow
        this == Kotlinx.Coroutines.Flow.flowCollector -> FlowCollector
        this == Remex.Handle.serverHandle -> ServerHandle
        isFunction -> Callback
        else -> null
    }

// The class of a function type, suspend or not, like (Int) -> Unit.
private val ClassId.isFunction: Boolean
    get() {
        val name = shortClassName.asString()
        val arity = name.substringAfter("Function", "").toIntOrNull() ?: return false

        return this == StandardClassIds.FunctionN(arity) ||
                this == StandardClassIds.SuspendFunctionN(arity)
    }
