package shuttle.plugins.compiler.fir.service

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.declarations.toAnnotationClassId
import org.jetbrains.kotlin.fir.expressions.FirAnnotation
import org.jetbrains.kotlin.fir.expressions.FirCall
import org.jetbrains.kotlin.fir.expressions.FirCollectionLiteral
import org.jetbrains.kotlin.fir.expressions.FirExpression
import org.jetbrains.kotlin.fir.expressions.FirGetClassCall
import org.jetbrains.kotlin.fir.expressions.FirLiteralExpression
import org.jetbrains.kotlin.fir.expressions.FirNamedArgumentExpression
import org.jetbrains.kotlin.fir.expressions.FirResolvedQualifier
import org.jetbrains.kotlin.fir.expressions.UnresolvedExpressionTypeAccess
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.coneTypeOrNull
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.plugins.compiler.Shuttle
import shuttle.plugins.compiler.fir.adapter.kotlinBuiltins

///////////////////////////////////////////////////////////////////////////
// Types
///////////////////////////////////////////////////////////////////////////

// How a function input or output is passed: nothing, a builtin, or a model with its twins.
internal sealed interface ServiceType {

    data object None : ServiceType

    data class Builtin(val value: ClassId, val primitive: ClassId, val reference: ClassId) : ServiceType

    // A transfer model has a single twin for both directions.
    data class Model(val model: ClassId, val transfer: Boolean) : ServiceType {

        val import: ClassId get() = model.createNestedClassId(if (transfer) Shuttle.Adapter.transferName else Shuttle.Adapter.importName)
        val export: ClassId get() = model.createNestedClassId(if (transfer) Shuttle.Adapter.transferName else Shuttle.Adapter.exportName)
    }

    companion object {

        private val builtins = kotlinBuiltins.indices.associate { index ->
            kotlinBuiltins[index] to Builtin(
                value = kotlinBuiltins[index],
                primitive = Shuttle.Primitive.builtins[index],
                reference = Shuttle.Client.Dsl.Reference.builtins[index]
            )
        }

        fun of(classId: ClassId, session: FirSession): ServiceType = when (classId) {
            StandardClassIds.Unit -> None
            else -> builtins[classId] ?: model(classId, session)
        }

        fun model(classId: ClassId, session: FirSession): Model {
            val symbol = session.symbolProvider.getClassLikeSymbolByClassId(classId)
            return Model(classId, symbol?.hasAnnotation(Shuttle.Annotation.FunctionTransfer.classId, session) == true)
        }
    }
}

///////////////////////////////////////////////////////////////////////////
// Description
///////////////////////////////////////////////////////////////////////////

internal class ServiceFunction(val name: Name, val input: ServiceType, val output: ServiceType)

internal class ServiceFault(val name: Name, val model: ClassId)

internal class ServiceDescription(
    val id: String,
    val functions: List<ServiceFunction>,
    val faults: List<ServiceFault>
)

// The names of a service's functions and faults, readable before annotation arguments are resolved.
internal class ServiceNames(val functions: List<Name>, val faults: List<Name>)

// The service a client service implements, found through its resolved supertypes.
private fun FirClassSymbol<*>.serviceSymbol(session: FirSession): FirClassLikeSymbol<*>? =
    resolvedSuperTypes.firstNotNullOfOrNull { supertype ->
        val classId = (supertype as? ConeClassLikeType)?.classId ?: return@firstNotNullOfOrNull null
        session.symbolProvider.getClassLikeSymbolByClassId(classId)
            ?.takeIf { it.hasAnnotation(Shuttle.Annotation.Service.classId, session) }
    }

internal fun FirClassSymbol<*>.implementedService(session: FirSession): ServiceDescription? =
    serviceSymbol(session)?.serviceDescription(session)

// Names are string literals, readable even when the class literals are not resolved yet.
// The IDE builds annotation arguments lazily, so the annotation is requested resolved even here.
internal fun FirClassSymbol<*>.implementedServiceNames(session: FirSession): ServiceNames? {
    val service = serviceSymbol(session)?.serviceAnnotation(session) ?: return null

    return ServiceNames(
        functions = service.elements(Shuttle.Annotation.Service.functions, position = 1).mapNotNull { function ->
            function.string(Shuttle.Annotation.Function.name, position = 0)?.let(Name::identifier)
        },
        faults = service.elements(Shuttle.Annotation.Service.faults, position = 2).mapNotNull { fault ->
            fault.string(Shuttle.Annotation.Fault.id, position = 0)?.let(Name::identifier)
        }
    )
}

// Types need resolved class literals. A service from source is resolved lazily here.
internal fun FirClassLikeSymbol<*>.serviceDescription(session: FirSession): ServiceDescription? {
    val service = serviceAnnotation(session) ?: return null

    val functions = service.elements(Shuttle.Annotation.Service.functions, position = 1).mapNotNull { function ->
        ServiceFunction(
            name = Name.identifier(function.string(Shuttle.Annotation.Function.name, position = 0) ?: return@mapNotNull null),
            input = function.classLiteral(Shuttle.Annotation.Function.input, position = 1)?.let { ServiceType.of(it, session) }
                ?: return@mapNotNull null,
            output = function.classLiteral(Shuttle.Annotation.Function.output, position = 2)?.let { ServiceType.of(it, session) }
                ?: return@mapNotNull null
        )
    }

    val faults = service.elements(Shuttle.Annotation.Service.faults, position = 2).mapNotNull { fault ->
        ServiceFault(
            name = Name.identifier(fault.string(Shuttle.Annotation.Fault.id, position = 0) ?: return@mapNotNull null),
            model = fault.classLiteral(Shuttle.Annotation.Fault.model, position = 1) ?: return@mapNotNull null
        )
    }

    return ServiceDescription(
        id = service.string(Shuttle.Annotation.Service.id, position = 0) ?: return null,
        functions = functions,
        faults = faults
    )
}

private fun FirClassLikeSymbol<*>.serviceAnnotation(session: FirSession): FirAnnotation? =
    resolvedAnnotationsWithArguments.firstOrNull { it.toAnnotationClassId(session) == Shuttle.Annotation.Service.classId }

// An argument by name, or by position while a source annotation is not resolved yet.
private fun FirExpression.rawArgument(name: Name, position: Int): FirExpression? {
    if (this is FirAnnotation) {
        argumentMapping.mapping[name]?.let { return it }
    }

    val arguments = (this as? FirCall)?.argumentList?.arguments ?: return null

    arguments.firstNotNullOfOrNull { argument ->
        (argument as? FirNamedArgumentExpression)?.takeIf { it.name == name }?.expression
    }?.let { return it }

    return arguments.filter { it !is FirNamedArgumentExpression }.getOrNull(position)
}

private fun FirExpression.elements(name: Name, position: Int): List<FirExpression> =
    (rawArgument(name, position) as? FirCollectionLiteral)?.argumentList?.arguments.orEmpty()

private fun FirExpression.string(name: Name, position: Int): String? =
    (rawArgument(name, position) as? FirLiteralExpression)?.value as? String

// A class literal argument, from a compiled annotation or from source once resolved.
// An unresolved literal gives null instead of failing, its declarations are generated later.
@OptIn(UnresolvedExpressionTypeAccess::class)
private fun FirExpression.classLiteral(name: Name, position: Int): ClassId? {
    val call = rawArgument(name, position) as? FirGetClassCall ?: return null

    (call.argument as? FirResolvedQualifier)?.qualifierSymbol?.classId?.let { return it }

    val kClass = call.coneTypeOrNull as? ConeClassLikeType ?: return null
    return (kClass.typeArguments.singleOrNull()?.type as? ConeClassLikeType)?.classId
}

internal fun ClassId.type(vararg arguments: ConeClassLikeType): ConeClassLikeType =
    constructClassLikeType(arrayOf(*arguments))
