package shuttle.client.external

import shuttle.client.compiler.references.Exportable

internal class InstantiatorScope : Instantiator.Scope {

    override val <T> Exportable<T>.value: T
        get() = TODO("Not yet implemented")
}