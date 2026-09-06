package shuttle.client.imports

import kotlin.reflect.KProperty1

internal fun interface PullResolver<Input, T> {

    fun resolve(input: Input): T

    operator fun <U> get(property: KProperty1<T, U>): PullResolver<Input, U> =
        NestedPullResolver(this, property)
}

internal object RootPullResolver: PullResolver<Any?, Any?> {

    override fun resolve(input: Any?): Any? = input

    @Suppress("UNCHECKED_CAST")
    operator fun <T> invoke(): PullResolver<T, T> = this as PullResolver<T, T>
}

internal class NestedPullResolver<Parent, Input, T>(
    private val parent: PullResolver<Parent, Input>,
    private val property: KProperty1<Input, T>
): PullResolver<Parent, T> {

    override fun resolve(input: Parent): T = property.get(parent.resolve(input))
}