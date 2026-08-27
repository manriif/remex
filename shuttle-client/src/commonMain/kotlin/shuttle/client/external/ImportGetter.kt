package shuttle.client.external

import kotlin.reflect.KProperty1

internal abstract class ImportGetter<Imports, T> {

    abstract val name: String

    abstract fun get(imports: Imports): T

    operator fun <N> get(property: KProperty1<T, N>): ImportGetter<Imports, N> =
        Nested(this, property)

    class Root<Imports>(override val name: String): ImportGetter<Imports, Imports>() {

        override fun get(imports: Imports): Imports = imports
    }

    class Nested<Imports, Parent, T>(
        private val parent: ImportGetter<Imports, Parent>,
        private val property: KProperty1<Parent, T>
    ) : ImportGetter<Imports, T>() {

        override val name: String
            get() = "${parent.name}.${property.name}"

        override fun get(imports: Imports): T = property.get(parent.get(imports))
    }
}