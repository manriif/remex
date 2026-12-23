package remex.compiler.fir.program

import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirFunctionCallChecker
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.expressions.FirFunctionCall
import org.jetbrains.kotlin.fir.expressions.resolvedArgumentMapping
import org.jetbrains.kotlin.fir.references.toResolvedCallableSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeTypeParameterType
import org.jetbrains.kotlin.fir.types.FirTypeProjectionWithVariance
import org.jetbrains.kotlin.fir.types.coneType
import org.jetbrains.kotlin.fir.types.type
import remex.compiler.Remex
import remex.compiler.fir.Crossing
import remex.compiler.fir.RemexErrors
import remex.compiler.fir.refusedElement

/**
 * Every adapter has the same type, so Kotlin accepts any of them where a function takes one. A
 * parameter that only takes some is marked, and the type that its adapter adapts is checked here.
 * The element of a collection is no flow, flow collector nor callback, and a type argument of a
 * generic function holds none, nor a server handle.
 *
 * An adapter typed by a type parameter is not seen here.
 */
internal object AdapterArgumentChecker : FirFunctionCallChecker(Common) {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(expression: FirFunctionCall) {
        val function = expression.calleeReference.toResolvedCallableSymbol() ?: return
        val session = context.session

        val arguments = expression.typeArguments.map { argument ->
            (argument as? FirTypeProjectionWithVariance)?.typeRef?.coneType
        }

        val types = function.typeParameterSymbols.map { it.name }.zip(arguments).toMap()

        expression.resolvedArgumentMapping?.forEach { [argument, parameter] ->
            val element = parameter.hasAnnotation(Remex.Annotation.elementAdapter, session)
            val plain = parameter.hasAnnotation(Remex.Annotation.typeArgumentAdapter, session)

            if (!element && !plain) {
                return@forEach
            }

            // Adapter<Value, Reference>: the type that the adapter adapts comes first.
            val declared = parameter.returnTypeRef.coneType.typeArguments.firstOrNull()?.type
            val name = (declared as? ConeTypeParameterType)?.lookupTag?.name
            val adapted = types[name] as? ConeClassLikeType ?: return@forEach
            val source = argument.source ?: expression.calleeReference.source

            if (element) {
                adapted.refusedElement?.let { refused ->
                    reporter.reportOn(source, RemexErrors.UNSUPPORTED_ELEMENT, refused.text)
                }
            } else {
                Crossing.Data.refuses(adapted, session)?.let { refused ->
                    reporter.reportOn(source, RemexErrors.UNSUPPORTED_TYPE_ARGUMENT, refused.text)
                }
            }
        }
    }
}
