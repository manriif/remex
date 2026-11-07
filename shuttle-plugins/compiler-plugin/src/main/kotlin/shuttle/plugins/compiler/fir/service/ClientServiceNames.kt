package shuttle.plugins.compiler.fir.service

import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name

internal object ClientServiceNames {

    val provider = Name.identifier("Provider")
    val impl = Name.identifier("Impl")
    val get = Name.identifier("get")
    val key = Name.identifier("key")
    val registrars = Name.identifier("registrars")
    val input = Name.identifier("input")
    val value = Name.identifier("value")
    val model = Name.identifier("model")
    val cause = Name.identifier("cause")
    val throwFunction = Name.identifier("Throw")
    val fault = Name.identifier("fault")
    val providerContext = Name.identifier("provider")
    val scopeContext = Name.identifier("scope")

    // The program-side name of a function or fault, like `Self` for `self`.
    fun program(name: Name): Name =
        Name.identifier(name.asString().replaceFirstChar(Char::uppercaseChar))

    // The generated interface declaring the inline functions a client service writes.
    fun inlines(clientService: ClassId): ClassId = ClassId(
        packageFqName = clientService.packageFqName,
        topLevelName = Name.identifier("${clientService.shortClassName}Inlines")
    )

    // The package of the program DSL of a client service.
    fun dsl(clientService: ClassId): FqName =
        clientService.packageFqName.child(Name.identifier("dsl"))

    // The Impl property of a function or fault, by its position in the service.
    fun property(name: Name, index: Int): Name = Name.identifier("$name$$index")
}
