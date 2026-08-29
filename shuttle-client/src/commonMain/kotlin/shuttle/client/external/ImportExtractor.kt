package shuttle.client.external

import kotlin.reflect.KProperty1

internal abstract class ImportExtractor<Imports, T> {

    abstract val name: String

    abstract fun get(imports: Imports): T

    operator fun <N> get(property: KProperty1<T, N>): ImportExtractor<Imports, N> =
        Child(this, property)

    class Root<Imports>(override val name: String) : ImportExtractor<Imports, Imports>() {

        override fun get(imports: Imports): Imports = imports
    }

    class Child<Imports, Parent, T>(
        private val parent: ImportExtractor<Imports, Parent>,
        private val property: KProperty1<Parent, T>
    ) : ImportExtractor<Imports, T>() {

        override val name: String
            get() = "${parent.name}.${property.name}"

        override fun get(imports: Imports): T = property.get(parent.get(imports))
    }
}