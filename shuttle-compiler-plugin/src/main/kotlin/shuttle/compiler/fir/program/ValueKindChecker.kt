package shuttle.compiler.fir.program

import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirFunctionCallChecker
import org.jetbrains.kotlin.fir.expressions.FirFunctionCall
import org.jetbrains.kotlin.fir.expressions.arguments
import org.jetbrains.kotlin.fir.expressions.resolvedArgumentMapping
import org.jetbrains.kotlin.fir.references.toResolvedCallableSymbol
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.types.ConeIntersectionType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.ConeStarProjection
import org.jetbrains.kotlin.fir.types.ConeTypeParameterType
import org.jetbrains.kotlin.fir.types.FirTypeProjectionWithVariance
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.coneType
import org.jetbrains.kotlin.fir.types.contains
import org.jetbrains.kotlin.fir.types.isNothingOrNullableNothing
import org.jetbrains.kotlin.fir.types.lowerBoundIfFlexible
import org.jetbrains.kotlin.fir.types.resolvedType
import org.jetbrains.kotlin.fir.types.type
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.ShuttleErrors

// Kotlin lets the type of a DSL call widen to what its values share, like an Int and a String
// compared as builtins. Their leaves differ, so a program cannot hold them as one value. Likewise
// Null alone has no shape, which only a value of a known type gives it.
internal object ValueKindChecker : FirFunctionCallChecker(Common) {

    private const val SHUTTLE_PACKAGE = "shuttle."

    // What values of several kinds share, which no value is on its own.
    private val SharedKinds = setOf(
        Shuttle.Reference.reference,
        Shuttle.Reference.builtin,
        Shuttle.Reference.comparable,
        Shuttle.Reference.typed,
        Shuttle.Reference.number,
        Shuttle.Reference.collection
    )

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(expression: FirFunctionCall) {
        val session = context.session
        val function = expression.calleeReference.toResolvedCallableSymbol() ?: return
        val dsl = function.callableId?.packageName?.asString()?.startsWith(SHUTTLE_PACKAGE)

        if (dsl != true || !function.resolvedStatus.effectiveVisibility.publicApi) {
            return
        }

        if (!context.insideBlock()) {
            return
        }

        val types = expression.typeArguments.mapNotNull { argument ->
            (argument as? FirTypeProjectionWithVariance)?.typeRef?.coneType
        }

        val nulls = (listOfNotNull(expression.explicitReceiver) + expression.arguments)
            .filter { it.resolvedType.isNull(session) }

        // Called on Null, only another value of the call gives it a shape.
        val onNull = expression.explicitReceiver?.resolvedType?.isNull(session) == true
        val typed = types.any { !it.isNothingOrNullableNothing && !it.isNull(session) }
        val shapeless = types.any { it.isNull(session) } && !expression.shapedByParameter() ||
                onNull && !typed

        when {
            shapeless -> {
                val source = nulls.firstOrNull()?.source ?: expression.calleeReference.source
                reporter.reportOn(source, ShuttleErrors.SHAPELESS_NULL)
            }

            types.any { it.sharesKinds(session) } -> {
                val source = expression.calleeReference.source
                reporter.reportOn(source, ShuttleErrors.INCOMPATIBLE_VALUES)
            }
        }
    }

    // A call passed to a parameter of a known type, like a field of a model, takes its shape.
    context(context: CheckerContext)
    private fun FirFunctionCall.shapedByParameter(): Boolean {
        val call = this
        val parents = context.containingElements.filterIsInstance<FirFunctionCall>()

        val parameter = parents.firstNotNullOfOrNull { parent ->
            parent.resolvedArgumentMapping?.entries?.firstOrNull { it.key == call }?.value
        } ?: return false

        return !parameter.returnTypeRef.coneType.contains { it is ConeTypeParameterType }
    }

    // The type of Null itself, which only gives a nullable field no shape of its own.
    private fun ConeKotlinType.isNull(session: FirSession): Boolean =
        isA(Shuttle.Client.NullLiterals.classId, session)

    // An optional shares kinds when what it holds does.
    private fun ConeKotlinType.sharesKinds(session: FirSession): Boolean {
        val type = fullyExpandedType(session).lowerBoundIfFlexible()

        if (type is ConeIntersectionType) {
            return type.intersectedTypes.any { it.isReference(session) }
        }

        if (type.classId == Shuttle.Reference.optional) {
            val held = type.typeArguments.singleOrNull()
            return held is ConeStarProjection || held?.type?.sharesKinds(session) == true
        }

        return type.classId in SharedKinds
    }
}
