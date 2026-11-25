package shuttle.compiler.fir.service.check

import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import shuttle.compiler.fir.ShuttleErrors
import shuttle.compiler.fir.service.FunctionKind
import shuttle.compiler.fir.service.ServiceNames
import shuttle.compiler.fir.service.SignatureFunction
import shuttle.compiler.fir.service.unreadableMembers

// Extensions and properties need a receiver, which cannot be left out. Shuttle closes resources
// itself. The server takes the receiver as a first parameter named receiver, so a declaration
// cannot use that name, nor take the same parameters as another of its name. Only an inline
// function may be generic, nothing else crosses the wire without a concrete type.
internal object DeclarationCheck : ServiceCheck {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(service: CheckedService) {
        val description = service.description

        description.functions.forEach { function ->
            val receiver = function.receiver
            val source = service.sourceOf(function.source, function.marker)
            val close = function.name == ServiceNames.close

            if (receiver != null && receiver in description.resources && close) {
                reporter.reportOn(source, ShuttleErrors.RESOURCE_CLOSE_FUNCTION, receiver)
            }

            val named = function.signature.parameters.any { (name, _) ->
                name == ServiceNames.receiver
            }

            if (function.signature.receiver != null && named) {
                reporter.reportOn(source, ShuttleErrors.RECEIVER_PARAMETER, function.displayName)
            }
        }

        val clashing = description.functions
            .filter { it.signature.receiver != null || !it.signature.property }
            .groupBy { it.signature.serverParameters }
            .values
            .filter { it.size > 1 }

        clashing.flatten().forEach { function ->
            reporter.reportOn(
                service.sourceOf(function.source, function.marker),
                ShuttleErrors.SERVER_SIGNATURE_CLASH,
                function.displayName
            )
        }

        service.declaration.symbol.unreadableMembers().forEach { member ->
            val name = member.symbol.callableId?.callableName ?: return@forEach
            reporter.reportOn(member.source, ShuttleErrors.UNREADABLE_SIGNATURE, name)
        }

        // A generic function takes the adapter of each type argument from its caller, and the
        // server holds their values without knowing their types.
        service.description.functions.forEach { function ->
            val signature = function.signature

            if (signature.typeParameters.isEmpty()) {
                return@forEach
            }

            val problem = when {
                signature.typeParameters.any { it.bounds.isNotEmpty() } -> {
                    "bounds a type parameter, whose values the server holds without their type"
                }

                function.kind != FunctionKind.Regular || signature.operator || function.flow -> {
                    "is not a regular function of the service body"
                }

                signature.defaulted.isNotEmpty() -> "has a default value"
                signature.callbacks.isNotEmpty() -> "takes a callback of the client"
                else -> return@forEach
            }

            reporter.reportOn(
                service.sourceOf(signature.source, signature.marker),
                ShuttleErrors.UNSUPPORTED_GENERIC_FUNCTION,
                function.name,
                problem
            )
        }
    }

    // The name and parameter types the server implements a function with, its receiver first.
    private val SignatureFunction.serverParameters: List<String>
        get() = listOf(name.asString()) +
                listOfNotNull(receiver?.canonical) +
                parameters.map { (_, type) -> type.canonical }
}
