package shuttle.compiler.fir.service.check

import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.compiler.KotlinBuiltins
import shuttle.compiler.fir.ShuttleErrors
import shuttle.compiler.fir.adapter.FunctionOutputTwin
import shuttle.compiler.fir.adapter.FunctionInputTwin
import shuttle.compiler.fir.adapter.Twin
import shuttle.compiler.fir.adapter.TwinField
import shuttle.compiler.fir.service.SignatureType
import shuttle.compiler.fir.service.isModel

// A callback of the client, which the server calls back while the function runs. A suspend one
// waits for the client like a suspend function does, so its function is suspend too. One that is
// not suspend blocks its caller until the client answers, so its function is not suspend either,
// and a @Blocking implementation calls it. It takes builtins and models, and gives one or nothing.
internal object ClientCallbackCheck : ServiceCheck {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(service: CheckedService) {
        val session = service.session
        val description = service.description

        // A builtin or a model the twin carries: an output for a value, an input for a result.
        fun crosses(type: SignatureType, twin: Twin): Boolean {
            val wire = type.wire(description.resources, description.handles)
            val model = type.arguments.isEmpty() && session.isModel(type.classId)

            return (type.classId in KotlinBuiltins || model) &&
                    twin.field(wire, session) is TwinField.Mapped
        }

        description.functions.forEach { function ->
            val signature = function.signature

            signature.parameters.filter { it.first in signature.callbacks }.forEach { (_, type) ->
                val values = type.arguments.dropLast(1).all { crosses(it, FunctionOutputTwin) }
                val result = type.arguments.lastOrNull()
                val unit = result == null || result.classId == StandardClassIds.Unit
                val gives = unit || crosses(result, FunctionInputTwin)

                val problem = when {
                    !type.isLambda || type.nullable -> "takes a callback that is not a function"

                    type.isSuspendLambda != function.suspend ->
                        "takes a callback, which is suspend exactly when its function is"

                    !values -> "takes a callback of a value that is not a builtin or a model"
                    !gives -> "takes a callback whose result is not a builtin or a model"
                    else -> null
                }

                if (problem != null) {
                    reporter.reportOn(
                        service.sourceOf(function.source, function.marker),
                        ShuttleErrors.UNSUPPORTED_CALLBACK,
                        function.displayName,
                        problem
                    )
                }
            }
        }
    }
}
