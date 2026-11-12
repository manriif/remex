package shuttle.compiler.fir.service

import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name

internal object ServerServiceNames {

    val value = Name.identifier("value")
    val registrars = Name.identifier("registrars")
    val service = Name.identifier("service")
    val reader = Name.identifier("reader")
    val writer = Name.identifier("writer")
    val blocking = Name.identifier("blocking")
    val model = Name.identifier("model")
    val asHandle = Name.identifier("asHandle")
    val resource = Name.identifier("resource")

    // The generated interface a server service implements.
    fun functions(serverService: ClassId): ClassId = ClassId(
        packageFqName = serverService.packageFqName,
        topLevelName = Name.identifier("${serverService.shortClassName}Functions")
    )
}
