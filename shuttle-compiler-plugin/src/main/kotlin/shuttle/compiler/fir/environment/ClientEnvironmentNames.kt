package shuttle.compiler.fir.environment

import org.jetbrains.kotlin.name.Name

internal object ClientEnvironmentNames {

    val impl = Name.identifier("Impl")
    val registrar = Name.identifier("registrar")

    fun service(index: Int): Name = Name.identifier("service$index")
}
