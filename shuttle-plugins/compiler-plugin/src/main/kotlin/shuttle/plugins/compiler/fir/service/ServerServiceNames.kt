package shuttle.plugins.compiler.fir.service

import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name

internal object ServerServiceNames {

    val value = Name.identifier("value")
    val throwable = Name.identifier("throwable")
    val registrars = Name.identifier("registrars")
    val service = Name.identifier("service")
    val reader = Name.identifier("reader")
    val writer = Name.identifier("writer")
    val model = Name.identifier("model")

    // The generated interface a server service implements.
    fun functions(serverService: ClassId): ClassId = ClassId(
        packageFqName = serverService.packageFqName,
        topLevelName = Name.identifier("${serverService.shortClassName}Functions")
    )
}
