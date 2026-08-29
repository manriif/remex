package shuttle.client.external

import shuttle.client.compiler.references.Export

internal class InstantiatorScope : Instantiator.Scope {

    override val <T> Export<T>.value: T
        get() = TODO("Not yet implemented")
}