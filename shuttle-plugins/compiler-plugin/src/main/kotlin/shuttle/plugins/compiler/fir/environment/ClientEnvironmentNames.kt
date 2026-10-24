package shuttle.plugins.compiler.fir.environment

import org.jetbrains.kotlin.name.Name

internal object ClientEnvironmentNames {

    val impl = Name.identifier("Impl")

    fun service(index: Int): Name = Name.identifier("service$index")
}
