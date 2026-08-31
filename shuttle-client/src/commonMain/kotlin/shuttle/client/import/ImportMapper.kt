package shuttle.client.import

import kotlin.reflect.KProperty1

internal fun interface ImportMapper<Imports, T> {

    fun get(imports: Imports): T

    operator fun <N> get(property: KProperty1<T, N>): ImportMapper<Imports, N> =
        Child(this, property)

    private class Child<Imports, Parent, T>(
        private val parent: ImportMapper<Imports, Parent>,
        private val property: KProperty1<Parent, T>
    ) : ImportMapper<Imports, T> {

        override fun get(imports: Imports): T = property.get(parent.get(imports))
    }

    companion object {

        private val Self = ImportMapper<Any, Any> { imports -> imports }

        @Suppress("UNCHECKED_CAST")
        fun <Imports> self(): ImportMapper<Imports, Imports> = Self as ImportMapper<Imports, Imports>
    }
}