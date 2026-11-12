package shuttle.client.dsl

import shuttle.adapter.Descriptor
import shuttle.adapter.ExportAdapter
import shuttle.annotation.ShuttleGeneratedApi

// A lambda a program passes to a service function, which calls it on the server. Its values are
// read like the output of a function, its result passed like the input of one. Without a result
// descriptor, it returns nothing.
@ShuttleGeneratedApi
public sealed interface ServiceLambda

@ShuttleGeneratedApi
public fun <R> ServiceLambda(
    suspend: Boolean,
    result: Descriptor<R>?,
    body: @BlockDsl BlockScope<Nothing>.() -> R
): ServiceLambda = ServiceLambdaImpl(suspend) {
    returning(result) { body() }
}

@ShuttleGeneratedApi
public fun <A, R> ServiceLambda(
    suspend: Boolean,
    a: ExportAdapter<A, *>,
    result: Descriptor<R>?,
    body: @BlockDsl BlockScope<Nothing>.(a: A) -> R
): ServiceLambda = ServiceLambdaImpl(suspend) {
    val first = value(a)
    returning(result) { body(first) }
}

@ShuttleGeneratedApi
public fun <A, B, R> ServiceLambda(
    suspend: Boolean,
    a: ExportAdapter<A, *>,
    b: ExportAdapter<B, *>,
    result: Descriptor<R>?,
    body: @BlockDsl BlockScope<Nothing>.(a: A, b: B) -> R
): ServiceLambda = ServiceLambdaImpl(suspend) {
    val first = value(a)
    val second = value(b)

    returning(result) { body(first, second) }
}

@ShuttleGeneratedApi
public fun <A, B, C, R> ServiceLambda(
    suspend: Boolean,
    a: ExportAdapter<A, *>,
    b: ExportAdapter<B, *>,
    c: ExportAdapter<C, *>,
    result: Descriptor<R>?,
    body: @BlockDsl BlockScope<Nothing>.(a: A, b: B, c: C) -> R
): ServiceLambda = ServiceLambdaImpl(suspend) {
    val first = value(a)
    val second = value(b)
    val third = value(c)

    returning(result) { body(first, second, third) }
}
