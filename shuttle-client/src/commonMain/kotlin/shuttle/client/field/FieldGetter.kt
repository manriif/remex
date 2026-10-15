package shuttle.client.field

import kotlin.reflect.KProperty1

internal fun interface FieldGetter<Input, T> {

    fun get(input: Input): T

    ///////////////////////////////////////////////////////////////////////////
    // Nested
    ///////////////////////////////////////////////////////////////////////////

    private object Self: FieldGetter<Any?, Any?> {

        override fun get(input: Any?): Any? = input
    }

    private class Nested<Root, Input, T>(
        val parent: FieldGetter<Root, Input>,
        val child: KProperty1<Input, T>
    ) : FieldGetter<Root, T> {

        override fun get(input: Root): T = child.get(parent.get(input))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Mapper
    ///////////////////////////////////////////////////////////////////////////

    interface Mapper<Root, Input> {

        fun <T> map(property: KProperty1<Input, T>): FieldGetter<Root, T>
    }

    private object SelfMapper : Mapper<Any?, Any?> {

        override fun <T> map(property: KProperty1<Any?, T>): FieldGetter<Any?, T> =
            FieldGetter(property)
    }

    private class NestedMapper<Parent, Child, Input>(
        private val parentMapper: Mapper<Parent, Child>,
        private val childProperty: KProperty1<Child, Input>
    ) : Mapper<Parent, Input> {

        override fun <T> map(property: KProperty1<Input, T>): FieldGetter<Parent, T> =
            Nested(parentMapper.map(childProperty), property)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        @Suppress("UNCHECKED_CAST")
        fun <Input> self(): FieldGetter<Input, Input> = Self as FieldGetter<Input, Input>

        @Suppress("UNCHECKED_CAST")
        fun <Input> selfMapper(): Mapper<Input, Input> = SelfMapper as Mapper<Input, Input>

        fun <Parent, Child, Input> nestedMapper(
            parentMapper: Mapper<Parent, Child>,
            childProperty: KProperty1<Child, Input>
        ): Mapper<Parent, Input> = NestedMapper(parentMapper, childProperty)
    }
}