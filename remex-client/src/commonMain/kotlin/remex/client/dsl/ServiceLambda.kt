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
package remex.client.dsl

import remex.adapter.Adapter
import remex.annotation.RemexGeneratedApi
import remex.client.adapter.Shape
import remex.client.compiler.block.ServiceLambdaImpl

/**
 * A lambda that a program passes to a service function, which the server calls while it runs or
 * keeps to call later. The generated function of the service creates it from the Kotlin lambda of
 * the program.
 */
@RemexGeneratedApi
public interface ServiceLambda

/**
 * Creates a [ServiceLambda] from [lambda]. The generated function of the service calls it.
 *
 * [body] reads the values of each call in order, like the output of a function, then passes the
 * result, like the input of one, as in
 * `ServiceLambda(suspend, lambda) { val a = value(Int.adapter); returning(result) { lambda(a) } }`.
 * A lambda that the program defined once with `Lambda` is passed as that one.
 */
@RemexGeneratedApi
public fun ServiceLambda(
    suspend: Boolean,
    lambda: Function<*>,
    body: ServiceLambdaScope.() -> Unit
): ServiceLambda = ServiceLambdaImpl(suspend, lambda, body)

/**
 * Builds the body of a [ServiceLambda]: its values, then its result.
 */
@RemexGeneratedApi
public interface ServiceLambdaScope {

    /**
     * Reads the next value of the call with [adapter].
     */
    public fun <A> value(adapter: Adapter<*, A>): A

    /**
     * Passes the value of [body] as the result, described by [result], or nothing when [result] is
     * null. A body that never ends normally, like one that throws, passes no result.
     *
     * A lambda kept with a narrower result type gives values laid out by that type, like a
     * `List<User>` where the function takes a `List<User?>`. The value is laid out like the [shape]
     * of the result first, which a result holding a collection needs.
     */
    public fun <R> returning(
        result: Adapter<*, R>?,
        shape: Shape? = null,
        body: @BlockDsl BlockScope<Nothing>.() -> R
    )
}
