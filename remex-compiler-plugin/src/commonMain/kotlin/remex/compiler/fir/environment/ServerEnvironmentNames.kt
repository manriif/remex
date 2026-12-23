package remex.compiler.fir.environment

import org.jetbrains.kotlin.name.Name

internal object ServerEnvironmentNames {

    val registrar = Name.identifier("registrar")

    /**
     * The type parameter of the metadata of the connections an environment takes.
     */
    val metadata = Name.identifier("M")
}
