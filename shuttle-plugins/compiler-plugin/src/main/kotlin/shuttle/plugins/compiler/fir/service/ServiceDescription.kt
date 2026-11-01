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
import org.jetbrains.kotlin.fir.expressions.FirQualifiedAccessExpression
import org.jetbrains.kotlin.fir.expressions.FirResolvedQualifier
import org.jetbrains.kotlin.fir.references.FirNamedReference
import org.jetbrains.kotlin.fir.expressions.UnresolvedExpressionTypeAccess
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.SymbolInternals
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.plugins.compiler.Shuttle
import shuttle.plugins.compiler.Shuttle.Annotation.Function as FunctionAnnotation
import shuttle.plugins.compiler.Shuttle.Annotation.FunctionTransfer as FunctionTransferAnnotation
import shuttle.plugins.compiler.Shuttle.Annotation.Service as ServiceAnnotation
import shuttle.plugins.compiler.fir.adapter.KotlinBuiltins
import shuttle.plugins.compiler.fir.faultParent
import shuttle.plugins.compiler.fir.isAbstractModel

///////////////////////////////////////////////////////////////////////////
// Types
///////////////////////////////////////////////////////////////////////////

// How a function input or output is passed: nothing, a builtin, or a model with its twins.
internal sealed interface ServiceType {

    data object None : ServiceType

    data class Builtin(
        val value: ClassId,
        val primitive: ClassId,
        val reference: ClassId
    ) : ServiceType

    // A transfer model has a single twin for both directions.
    data class Model(val model: ClassId, val transfer: Boolean) : ServiceType {

        val import: ClassId
            get() = twin(Shuttle.Adapter.importName)

        val export: ClassId
            get() = twin(Shuttle.Adapter.exportName)

        private fun twin(name: Name): ClassId =
            model.createNestedClassId(if (transfer) Shuttle.Adapter.transferName else name)
    }

    companion object {

        private val Builtins = KotlinBuiltins.indices.associate { index ->
            KotlinBuiltins[index] to Builtin(
                value = KotlinBuiltins[index],
                primitive = Shuttle.Primitive.builtins[index],
                reference = Shuttle.Client.Dsl.Reference.builtins[index]
            )
        }

        fun of(classId: ClassId, session: FirSession): ServiceType = when (classId) {
            StandardClassIds.Unit -> None
            else -> Builtins[classId] ?: model(classId, session)
        }

        fun model(classId: ClassId, session: FirSession): Model {
            val symbol = session.symbolProvider.getClassLikeSymbolByClassId(classId)
            val transfer = symbol?.hasAnnotation(FunctionTransferAnnotation.classId, session)

            return Model(classId, transfer == true)
        }
    }
}

///////////////////////////////////////////////////////////////////////////
// Description
///////////////////////////////////////////////////////////////////////////

internal class ServiceFunction(
    val name: Name,
    val input: ServiceType,
    val output: ServiceType,
    val suspend: Boolean
)

// A fault model, its parent fault, and whether it is an abstract group.
internal class ServiceFault(
    val name: Name,
    val model: ClassId,
    val parent: ClassId?,
    val abstract: Boolean
) {

    // Programs only catch an abstract fault, they also create a concrete one.
    fun catchable(): ClassId =
        if (abstract) Shuttle.Client.Fault.catchable else Shuttle.Client.Fault.concreteCatchable
}

internal class ServiceDescription(
    val id: String,
    val functions: List<ServiceFunction>,
    val faults: List<ServiceFault>
)

// The names of a service's functions and faults.
// They are readable before annotation arguments are resolved.
internal class ServiceNames(val functions: List<Name>, val faults: List<Name>)

// The service a client service implements, found through its resolved supertypes.
private fun FirClassSymbol<*>.serviceSymbol(session: FirSession): FirClassLikeSymbol<*>? =
    resolvedSuperTypes.firstNotNullOfOrNull { supertype ->
        val classId = (supertype as? ConeClassLikeType)?.classId ?: return@firstNotNullOfOrNull null

        session.symbolProvider.getClassLikeSymbolByClassId(classId)
            ?.takeIf { it.hasAnnotation(ServiceAnnotation.classId, session) }
    }

internal fun FirClassSymbol<*>.implementedService(session: FirSession): ServiceDescription? =
    serviceSymbol(session)?.serviceDescription(session)

// Names are string literals, readable even when the class literals are not resolved yet.
// The IDE builds annotation arguments lazily.
// So the annotation is requested resolved even here.
internal fun FirClassSymbol<*>.implementedServiceNames(session: FirSession): ServiceNames? {
    val service = serviceSymbol(session)?.serviceAnnotation(session) ?: return null

    val functions = service.elements(ServiceAnnotation.functions, position = 1)
        .mapNotNull { it.string(FunctionAnnotation.name, position = 0) }
        .map(Name::identifier)

    val faults = service.elements(ServiceAnnotation.faults, position = 2)
        .mapNotNull { it.className() }
        .map(::faultName)

    return ServiceNames(functions, faults)
}

// Types need resolved class literals. A service from source is resolved lazily here.
// Before its annotation arguments resolve, they come from the supertype phase.
@OptIn(SymbolInternals::class)
internal fun FirClassLikeSymbol<*>.serviceDescription(session: FirSession): ServiceDescription? {
    val service = serviceAnnotation(session) ?: return null
    val literals = fir.serviceClassLiterals.orEmpty()

    val functions = service.elements(ServiceAnnotation.functions, position = 1)
        .mapNotNull { it.serviceFunction(session, literals) }

    val faults = service.elements(ServiceAnnotation.faults, position = 2)
        .mapNotNull { it.serviceFault(session, literals) }

    return ServiceDescription(
        id = service.string(ServiceAnnotation.id, position = 0) ?: return null,
        functions = functions,
        faults = faults
    )
}

private fun FirExpression.serviceFunction(
    session: FirSession,
    literals: Map<Int, ClassId>
): ServiceFunction? {
    val name = string(FunctionAnnotation.name, position = 0) ?: return null
    val input = classLiteral(FunctionAnnotation.input, position = 1, literals) ?: return null
    val output = classLiteral(FunctionAnnotation.output, position = 2, literals) ?: return null

    return ServiceFunction(
        name = Name.identifier(name),
        input = ServiceType.of(input, session),
        output = ServiceType.of(output, session),
        suspend = boolean(FunctionAnnotation.suspend, position = 3) ?: false
    )
}

// The modality is read raw, the fault may not have its status resolved yet.
private fun FirExpression.serviceFault(
    session: FirSession,
    literals: Map<Int, ClassId>
): ServiceFault? {
    val model = classLiteral(literals) ?: return null
    val symbol = session.symbolProvider.getClassLikeSymbolByClassId(model) as? FirClassSymbol<*>

    return ServiceFault(
        name = faultName(model.shortClassName),
        model = model,
        parent = symbol?.faultParent(session)?.classId,
        abstract = symbol?.isAbstractModel == true
    )
}

// A fault is named after its class, like `paymentRefused` for PaymentRefused.
// A leading acronym is lowered like Kotlin does, `sqLiteException` for SQLiteException.
internal fun faultName(className: Name): Name {
    val name = className.asString()
    val capitals = name.takeWhile(Char::isUpperCase).length

    // The last capital of an acronym starts the next word.
    val lowered = if (capitals > 1 && capitals < name.length) capitals - 1 else capitals

    return Name.identifier(name.take(lowered).lowercase() + name.drop(lowered))
}

// The class name of a class literal, readable before the literal is resolved.
private fun FirExpression.className(): Name? {
    val argument = (this as? FirGetClassCall)?.argument ?: return null

    return when (argument) {
        is FirResolvedQualifier -> argument.qualifierSymbol?.classId?.shortClassName
        is FirQualifiedAccessExpression -> (argument.calleeReference as? FirNamedReference)?.name
        else -> classLiteral()?.shortClassName
    }
}

private fun FirClassLikeSymbol<*>.serviceAnnotation(session: FirSession): FirAnnotation? =
    resolvedAnnotationsWithArguments.firstOrNull { annotation ->
        annotation.toAnnotationClassId(session) == ServiceAnnotation.classId
    }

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

private fun FirExpression.boolean(name: Name, position: Int): Boolean? =
    (rawArgument(name, position) as? FirLiteralExpression)?.value as? Boolean

// A class literal argument, from a compiled annotation or from source once resolved.
// An unresolved literal gives null instead of failing, its declarations are generated later.
private fun FirExpression.classLiteral(
    name: Name,
    position: Int,
    literals: Map<Int, ClassId>
): ClassId? = rawArgument(name, position)?.classLiteral(literals)

// The literals resolved in the supertype phase stand in for an unresolved one.
private fun FirExpression.classLiteral(literals: Map<Int, ClassId>): ClassId? =
    classLiteral() ?: source?.startOffset?.let(literals::get)

@OptIn(UnresolvedExpressionTypeAccess::class)
private fun FirExpression.classLiteral(): ClassId? {
    val call = this as? FirGetClassCall ?: return null

    (call.argument as? FirResolvedQualifier)?.qualifierSymbol?.classId?.let { return it }

    val kClass = call.coneTypeOrNull as? ConeClassLikeType ?: return null
    return (kClass.typeArguments.singleOrNull()?.type as? ConeClassLikeType)?.classId
}

internal fun ClassId.type(vararg arguments: ConeClassLikeType): ConeClassLikeType =
    constructClassLikeType(arrayOf(*arguments))

// The Kotlin type of a function input or output.
internal fun ServiceType.value(): ConeClassLikeType = when (this) {
    ServiceType.None -> StandardClassIds.Unit.type()
    is ServiceType.Builtin -> value.type()
    is ServiceType.Model -> model.type()
}
