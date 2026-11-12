package shuttle.compiler.fir.service

import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name

internal object ClientServiceNames {

    val provider = Name.identifier("Provider")
    val stub = Name.identifier("Stub")
    val service = Name.identifier("service")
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

    // The container a direct call on an object takes as context.
    val container = Name.identifier("container")

    // The program-side name of a function or fault, like `Self` for `self`.
    fun program(name: Name): Name =
        Name.identifier(name.asString().replaceFirstChar(Char::uppercaseChar))

    // The generated interface declaring the inline functions a client service writes.
    fun inlines(clientService: ClassId): ClassId = ClassId(
        packageFqName = clientService.packageFqName,
        topLevelName = Name.identifier("${clientService.shortClassName}Inlines")
    )

    // The generated object holding the models synthesized for functions of the service body.
    fun signatures(clientService: ClassId): ClassId = ClassId(
        packageFqName = clientService.packageFqName,
        topLevelName = Name.identifier("${clientService.shortClassName}Signatures")
    )

    // The synthesized input and output models of a function, by its key, like Lookup3fa94c21Input.
    fun signatureInput(signatures: ClassId, name: Name, key: String): ClassId =
        signatures.createNestedClassId(Name.identifier("${program(name)}${key}Input"))

    fun signatureOutput(signatures: ClassId, name: Name, key: String): ClassId =
        signatures.createNestedClassId(Name.identifier("${program(name)}${key}Output"))

    // The package of the program DSL of a client service.
    fun dsl(clientService: ClassId): FqName =
        clientService.packageFqName.child(Name.identifier("dsl"))

    // The Impl property of a function, by its key, or of a fault, by its position.
    fun property(name: Name, key: String): Name = Name.identifier("$name$$key")
}
