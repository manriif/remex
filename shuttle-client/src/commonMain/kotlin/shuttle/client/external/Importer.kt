package shuttle.client.external

import shuttle.codec.Encoder
import shuttle.codec.encode
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal class Importer<Imports, T>(
    private val resolver: Resolver<Imports, T>,
    private val type: ValueType<T>
) {

    fun import(scope: Encoder.Scope, imports: Imports) {
        type.encode(scope, resolver.get(imports))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Resolver
    ///////////////////////////////////////////////////////////////////////////

    internal abstract class Resolver<Imports, T> {

        abstract val name: String

        abstract fun get(imports: Imports): T

        operator fun <N> get(property: KProperty1<T, N>): Resolver<Imports, N> =
            Child(this, property)

        class Root<Imports>(override val name: String) : Resolver<Imports, Imports>() {

            override fun get(imports: Imports): Imports = imports
        }

        class Child<Imports, Parent, T>(
            private val parent: Resolver<Imports, Parent>,
            private val property: KProperty1<Parent, T>
        ) : Resolver<Imports, T>() {

            override val name: String
                get() = "${parent.name}.${property.name}"

            override fun get(imports: Imports): T = property.get(parent.get(imports))
        }
    }
}