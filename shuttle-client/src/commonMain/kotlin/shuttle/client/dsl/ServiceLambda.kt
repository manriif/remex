package shuttle.client.dsl

import shuttle.adapter.Descriptor
import shuttle.adapter.ExportAdapter
import shuttle.annotation.ShuttleGeneratedApi
import shuttle.client.compiler.block.ServiceLambdaImpl

// A lambda a program passes to a service function, which calls it on the server. Its values are
// read like the output of a function, its result passed like the input of one. Without a result
// descriptor, it returns nothing.
@ShuttleGeneratedApi
public interface ServiceLambda

// The values are read in order, then the result is returned, like
// ServiceLambda(suspend) { val a = value(Int.adapter); returning(result) { body(a) } }.
@ShuttleGeneratedApi
public fun ServiceLambda(suspend: Boolean, body: ServiceLambdaScope.() -> Unit): ServiceLambda =
    ServiceLambdaImpl(suspend, body)

// Builds the body of a lambda: its values, then its result.
@ShuttleGeneratedApi
public interface ServiceLambdaScope {

    public fun <A> value(adapter: ExportAdapter<A, *>): A

    // A body that never ends normally, like one throwing, pushes no result.
    public fun <R> returning(result: Descriptor<R>?, body: @BlockDsl BlockScope<Nothing>.() -> R)
}
