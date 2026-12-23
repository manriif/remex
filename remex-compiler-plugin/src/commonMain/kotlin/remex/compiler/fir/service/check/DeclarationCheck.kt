package remex.compiler.fir.service.check

import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.unsubstitutedScope
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.declarations.utils.isAbstract
import org.jetbrains.kotlin.fir.scopes.processAllFunctions
import org.jetbrains.kotlin.fir.scopes.processAllProperties
import org.jetbrains.kotlin.fir.symbols.impl.FirCallableSymbol
import org.jetbrains.kotlin.fir.unwrapFakeOverrides
import org.jetbrains.kotlin.name.ClassId
import remex.compiler.fir.RemexErrors
import remex.compiler.fir.service.FunctionKind
import remex.compiler.fir.service.ServiceNames
import remex.compiler.fir.service.SignatureFunction
import remex.compiler.fir.service.genericProperties
import remex.compiler.fir.service.unreadableMembers

/**
 * Extensions and properties need a receiver, which cannot be left out. Remex closes resources
 * itself. The server takes the receiver as a first parameter named receiver, so a declaration
 * cannot use that name, nor take the same parameters as another of its name. A generic function
 * takes the adapters of its type arguments, which a property or an operator has no room for. A
 * service offers the abstract members of its own body only, so it cannot inherit others.
 */
internal object DeclarationCheck : ServiceCheck {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(service: CheckedService) {
        val description = service.description

        description.functions.forEach { function ->
            val receiver = function.receiver
            val source = service.sourceOf(function.source, function.marker)
            val close = function.name == ServiceNames.close

            if (receiver != null && receiver in description.resources && close) {
                reporter.reportOn(source, RemexErrors.RESOURCE_CLOSE_FUNCTION, receiver)
            }

            val named = function.signature.parameters.any { [name, _] ->
                name == ServiceNames.receiver
            }

            if (function.signature.receiver != null && named) {
                reporter.reportOn(source, RemexErrors.RECEIVER_PARAMETER, function.displayName)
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
                RemexErrors.SERVER_SIGNATURE_CLASH,
                function.displayName
            )
        }

        service.declaration.symbol.unreadableMembers().forEach { member ->
            val name = member.symbol.callableId?.callableName ?: return@forEach
            reporter.reportOn(member.source, RemexErrors.UNREADABLE_SIGNATURE, name)
        }

        val inherited = service.declaration.classesOfInheritedMembers()

        if (inherited.isNotEmpty()) {
            reporter.reportOn(service.declaration.source, RemexErrors.INHERITED_MEMBERS, inherited)
        }

        // A generic function takes the adapter of each type argument from its caller, and the
        // server holds their values without knowing their types.
        service.declaration.symbol.genericProperties().forEach { property ->
            reporter.reportOn(
                property.source,
                RemexErrors.UNSUPPORTED_GENERIC_FUNCTION,
                property.name,
                "is a property, which takes no adapter"
            )
        }

        service.description.functions.forEach { function ->
            val signature = function.signature

            if (signature.typeParameters.isEmpty()) {
                return@forEach
            }

            val problem = when {
                signature.typeParameters.any { it.bounds.isNotEmpty() } -> {
                    "bounds a type parameter, whose values the server holds without their type"
                }

                signature.operator -> "is an operator, whose arity leaves no room for an adapter"
                function.kind is FunctionKind.Factory -> "creates a composite"
                else -> return@forEach
            }

            reporter.reportOn(
                service.sourceOf(signature.source, signature.marker),
                RemexErrors.UNSUPPORTED_GENERIC_FUNCTION,
                function.name,
                problem
            )
        }
    }

    // The name and parameter types the server implements a function with, its receiver first.
    private val SignatureFunction.serverParameters: List<String>
        get() = buildList {
            addAll(listOf(name.asString()))
            addAll(listOfNotNull(receiver?.canonical))
            parameters.mapTo(this) { [_, type] -> type.canonical }
        }

    // The classes that declare the abstract members the service inherits and does not declare
    // again. The scope copies the members of a generic supertype into the service, and merges
    // those that two supertypes share, so each one is traced back to its declaration.
    context(context: CheckerContext)
    private fun FirRegularClass.classesOfInheritedMembers(): List<ClassId> {
        val members = mutableListOf<FirCallableSymbol<*>>()
        val scope = symbol.unsubstitutedScope()

        scope.processAllFunctions { members += it }
        scope.processAllProperties { members += it }

        return members.filter { it.isAbstract }
            .mapNotNull { it.unwrapFakeOverrides().callableId?.classId }
            .filter { it != symbol.classId }
            .distinct()
    }
}
