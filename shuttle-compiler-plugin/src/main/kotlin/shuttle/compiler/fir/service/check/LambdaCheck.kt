package shuttle.compiler.fir.service.check

import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.compiler.fir.ShuttleErrors
import shuttle.compiler.fir.adapter.FunctionOutputTwin
import shuttle.compiler.fir.adapter.TwinField
import shuttle.compiler.fir.service.ServiceDescription
import shuttle.compiler.fir.service.SignatureType

// A lambda is a trailing parameter of a function, like a Kotlin trailing lambda. The server calls
// it while the function runs, so it takes values the function could return, at most 22, and gives
// a result the function could take. Its receiver is a marker, which programs get as a context.
// Only programs pass lambdas.
internal object LambdaCheck : ServiceCheck {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(service: CheckedService) {
        val description = service.description
        val markers = description.resources + description.handles

        fun crosses(type: SignatureType) = FunctionOutputTwin.field(
            type.wire(description.resources, description.handles),
            service.session
        ) is TwinField.Mapped

        description.functions.forEach { function ->
            val signature = function.signature
            val lambdas = signature.lambdas.map { it.second }
            val values = lambdas.flatMap { it.arguments.dropLast(1) }
            val results = lambdas.map { it.arguments.last() }

            // A callback of the client is a value, which the next check sees to.
            val passed = signature.values.filter { (name, _) -> name !in signature.callbacks }

            val problem = when {
                passed.any { it.second.holdsLambda } ->
                    "takes a lambda before a value, a lambda comes last like a trailing one"

                lambdas.isEmpty() -> null
                function.flow -> "returns a flow, which runs once it returned, so takes no lambda"
                function.operator -> "is an operator, which takes no lambda"

                signature.lambdas.any { (name, _) ->
                    name in signature.defaulted && name !in signature.nullDefaulted
                } -> "defaults a lambda to something else than null"

                lambdas.any { it.arguments.size > 23 } -> "takes a lambda of more than 22 values"

                lambdas.any { it.extension && it.arguments.first().classId !in markers } ->
                    "takes a lambda whose receiver is not a resource or handle marker"

                (values + results).any { it.holdsLambda } ->
                    "takes a lambda taking or giving another one"

                !values.all(::crosses) -> "takes a lambda of a value no function could return"

                results.any { !it.isLambdaResult(description) } ->
                    "takes a lambda whose result is a resource, nullable or generic"

                else -> null
            }

            if (problem != null) {
                reporter.reportOn(
                    service.sourceOf(function.source, function.marker),
                    ShuttleErrors.UNSUPPORTED_LAMBDA,
                    function.displayName,
                    problem
                )
            }
        }
    }

    // What a program passes back as is: nothing, or a value that is not nullable nor generic.
    // A resource is not supported yet.
    private fun SignatureType.isLambdaResult(service: ServiceDescription): Boolean = when {
        classId == StandardClassIds.Unit -> true
        nullable || arguments.isNotEmpty() -> false
        classId in service.resources -> false
        else -> true
    }
}
