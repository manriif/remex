package shuttle.plugins.compiler.fir.environment

import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name

internal object ServerEnvironmentNames {

    // The invoke parameter of a server service, like `intServerService`.
    fun service(serverService: ClassId): Name = Name.identifier(
        serverService.shortClassName.asString().replaceFirstChar(Char::lowercaseChar)
    )
}
