package shuttle.plugins.compiler.fir.service

import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name

internal object ClientServiceNames {

    val provider = Name.identifier("Provider")
    val impl = Name.identifier("Impl")
    val get = Name.identifier("get")
    val key = Name.identifier("key")
    val registrars = Name.identifier("registrars")
    val input = Name.identifier("input")
    val model = Name.identifier("model")
    val cause = Name.identifier("cause")
    val providerContext = Name.identifier("provider")
    val scopeContext = Name.identifier("scope")

    // The program-side name of a function or fault, like `Self` for `self`.
    fun program(name: Name): Name =
        Name.identifier(name.asString().replaceFirstChar(Char::uppercaseChar))

    // The generated interface declaring the fault reconstructions of a client service.
    fun faults(clientService: ClassId): ClassId = ClassId(
        packageFqName = clientService.packageFqName,
        topLevelName = Name.identifier("${clientService.shortClassName}Faults")
    )

    // The Impl property of a function or fault, by its position in the service.
    fun property(name: Name, index: Int): Name = Name.identifier("$name$$index")
}
