package shuttle.compiler.fir.service.check

import org.jetbrains.kotlin.KtSourceElement
import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.MppCheckerKind.Common
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirDeclarationChecker
import org.jetbrains.kotlin.fir.declarations.FirFile
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.declarations.getAnnotationByClassId
import org.jetbrains.kotlin.fir.declarations.primaryConstructorIfAny
import org.jetbrains.kotlin.fir.expressions.FirAnnotation
import org.jetbrains.kotlin.fir.expressions.FirExpression
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import shuttle.compiler.fir.HeldType
import shuttle.compiler.fir.classIdIn
import shuttle.compiler.fir.declaringFile
import shuttle.compiler.fir.heldTypes
import shuttle.compiler.fir.service.ServiceDescription
import shuttle.compiler.fir.service.ServiceFunction
import shuttle.compiler.fir.service.ServiceType
import shuttle.compiler.fir.service.SignatureFunction
import shuttle.compiler.fir.service.SignatureModel
import shuttle.compiler.fir.service.annotationEntries
import shuttle.compiler.fir.service.serviceDescription
import shuttle.compiler.Shuttle.Annotation.Service as ServiceAnnotation

// Checks a service and the members of its markers, one concern per check.
internal object ServiceChecker : FirDeclarationChecker<FirRegularClass>(Common) {

    private val Checks = listOf(
        FaultListCheck,
        CompositeCheck,
        MarkerCheck,
        DeclarationCheck,
        DefaultCheck,
        OperatorCheck,
        FlowCheck,
        LambdaCheck,
        ClientCallbackCheck,
        InlineCheck,
        HiddenModelCheck,
        HeldTypeCheck
    )

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(declaration: FirRegularClass) {
        val session = context.session
        val annotation = declaration.getAnnotationByClassId(ServiceAnnotation.classId, session)
            ?: return

        val description = declaration.symbol.serviceDescription(session) ?: return
        val service = CheckedService(declaration, description, annotation, session)

        Checks.forEach { it.check(service) }
    }
}

// A check of one concern of a service.
internal interface ServiceCheck {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    fun check(service: CheckedService)
}

// A service being checked, with its description and its annotation.
internal class CheckedService(
    val declaration: FirRegularClass,
    val description: ServiceDescription,
    val annotation: FirAnnotation,
    val session: FirSession
) {

    val file: FirFile? = declaration.symbol.declaringFile()

    // Where a diagnostic about a declaration goes: on it when the file of the service holds it,
    // on the service annotation otherwise, since a checker reports into the file it checks. A
    // member of a marker is written in the file of its marker.
    fun sourceOf(source: KtSourceElement?, marker: ClassId? = null): KtSourceElement? {
        val symbol = marker?.let { session.symbolProvider.getClassLikeSymbolByClassId(it) }
        val local = marker == null || symbol?.declaringFile() == file

        return source?.takeIf { local } ?: annotation.source
    }

    // The expressions of an array argument of the service annotation, as written.
    fun entries(argument: Name, position: Int): List<FirExpression> =
        declaration.symbol.annotationEntries(ServiceAnnotation.classId, argument, position, session)

    // Each class an array argument of the service annotation lists, where it is written.
    fun classEntries(argument: Name, position: Int): List<Pair<ClassId, KtSourceElement?>> =
        entries(argument, position).mapNotNull { entry ->
            entry.classIdIn(file)?.let { it to entry.source }
        }
}

///////////////////////////////////////////////////////////////////////////
// Functions
///////////////////////////////////////////////////////////////////////////

// How a diagnostic names a function, after the class of its receiver like Connection.execute.
internal fun functionName(receiver: ClassId?, name: Name): String =
    receiver?.let { "${it.relativeClassName}.$name" } ?: name.asString()

internal val ServiceFunction.displayName: String
    get() = functionName(receiver, name)

internal val SignatureFunction.displayName: String
    get() = functionName(receiver?.classId, name)

// The input model and the types its value holds, at any depth. A synthesized model is read from
// the signature, since it is written in the client module. A plain input holds nothing more.
internal fun ServiceFunction.inputTypes(session: FirSession): List<HeldType> =
    heldTypes(input, models?.input, session)

internal fun ServiceFunction.outputTypes(session: FirSession): List<HeldType> =
    heldTypes(output, models?.output, session)

private fun heldTypes(
    type: ServiceType,
    synthesized: SignatureModel?,
    session: FirSession
): List<HeldType> {
    val model = (type as? ServiceType.Model)?.model?.constructClassLikeType()
    val roots = synthesized?.fields?.map { it.second } ?: listOfNotNull(model)

    return roots.flatMap { it.heldTypes(session) }
}

// The field types of a model input, in order. A synthesized model is read from the signature,
// since it is written in the client module.
internal fun ServiceFunction.inputFields(session: FirSession): List<ConeClassLikeType> =
    models?.input?.fields?.map { it.second } ?: input.fieldTypes(session)

private fun ServiceType.fieldTypes(session: FirSession): List<ConeClassLikeType> {
    val model = (this as? ServiceType.Model)?.model ?: return emptyList()
    val symbol = session.symbolProvider.getClassLikeSymbolByClassId(model) as? FirClassSymbol<*>

    return symbol?.primaryConstructorIfAny(session)?.valueParameterSymbols.orEmpty()
        .mapNotNull { it.resolvedReturnType.fullyExpandedType(session) as? ConeClassLikeType }
}
