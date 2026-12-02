package remex.client.dsl

import remex.adapter.Descriptor
import remex.adapter.ExportAdapter
import remex.annotation.RemexGeneratedApi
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
    public fun <A> value(adapter: ExportAdapter<A, *>): A

    /**
     * Passes the value of [body] as the result, described by [result], or nothing when [result] is
     * null. A body that never ends normally, like one that throws, passes no result.
     */
    public fun <R> returning(result: Descriptor<R>?, body: @BlockDsl BlockScope<Nothing>.() -> R)
}
