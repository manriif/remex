package shuttle.compiler.fir.service

import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.FirElement
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.declarations.DirectDeclarationsAccess
import org.jetbrains.kotlin.fir.declarations.FirDeclarationOrigin
import org.jetbrains.kotlin.fir.declarations.FirNamedFunction
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.expressions.FirExpression
import org.jetbrains.kotlin.fir.expressions.FirQualifiedAccessExpression
import org.jetbrains.kotlin.fir.expressions.FirThisReceiverExpression
import org.jetbrains.kotlin.fir.references.toResolvedSymbol
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.FirBasedSymbol
import org.jetbrains.kotlin.fir.symbols.SymbolInternals
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.coneType
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.fir.types.isMarkedNullable
import org.jetbrains.kotlin.fir.types.isSomeFunctionType
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.fir.visitors.FirVisitorVoid
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.ShuttleErrors
import shuttle.compiler.fir.adapter.Twin

// Extensions and properties need a receiver, which cannot be left out. Shuttle closes resources
// itself. The server takes the receiver as a first parameter named receiver, so a declaration
// cannot use that name, nor take the same parameters as another of its name. Only an inline
// function may be generic, nothing else crosses the wire without a concrete type.
internal object DeclarationCheck : ServiceCheck {

    @OptIn(DirectDeclarationsAccess::class)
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

// A default runs on the side leaving its parameter out: the client of a direct call, or the
// server of a program. Neither holds the service, nor a resource or handle as declared. Functions
// of the same receiver differing only by nullability would clash on the JVM. The members of the
// markers declared in this module are checked too, their marker being their receiver.
internal object DefaultCheck : ServiceCheck {

    // A server function, with its receiver and the marker declaring it, if any.
    private class Served(
        val function: FirNamedFunction,
        val receiver: ConeKotlinType?,
        val marker: ClassId?
    ) {

        val types: List<ConeKotlinType>
            get() = listOfNotNull(receiver) +
                    function.valueParameters.map { it.returnTypeRef.coneType }
    }

    @OptIn(DirectDeclarationsAccess::class, SymbolInternals::class)
    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(service: CheckedService) {
        val session = service.session
        val markers = service.description.resources + service.description.handles
        val functions = service.declaration.declarations.filterIsInstance<FirNamedFunction>()

        functions.forEach { function ->
            val receiver = function.receiverParameter
                ?.takeIf { it.typeRef.coneType.holdsMarker(markers) }
                ?.symbol

            checkDefaults(service, function, receiver, marker = null, markers)
        }

        val sourceMarkers = markers
            .mapNotNull { session.symbolProvider.getClassLikeSymbolByClassId(it) }
            .filterIsInstance<FirRegularClassSymbol>()
            .filter { it.origin == FirDeclarationOrigin.Source }
            .distinct()

        // A marker member and an extension of the service body on its marker are both server
        // functions taking the marker.
        val members = sourceMarkers.flatMap { marker ->
            marker.fir.declarations.filterIsInstance<FirNamedFunction>().map { function ->
                checkDefaults(service, function, marker, marker.classId, markers)
                Served(function, marker.classId.constructClassLikeType(), marker.classId)
            }
        }

        // An inline function has neither, its program functions get JVM names of their own.
        val served = functions
            .filter { !it.hasAnnotation(Shuttle.Annotation.Inline.classId, session) }
            .map { Served(it, it.receiverParameter?.typeRef?.coneType, marker = null) }

        checkErasure(service, served + members)
    }

    // A default may read neither the service, nor a receiver holding a marker, nor a parameter
    // holding one.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkDefaults(
        service: CheckedService,
        function: FirNamedFunction,
        receiver: FirBasedSymbol<*>?,
        marker: ClassId?,
        markers: List<ClassId>
    ) {
        val written = marker ?: function.receiverParameter?.typeRef?.coneType?.classId
        val name = functionName(written, function.name)

        // A lambda holding a marker defaults to null, which reads nothing.
        val handled = function.valueParameters
            .filter { it.returnTypeRef.coneType.holdsMarker(markers) }
            .filter { !it.returnTypeRef.coneType.isSomeFunctionType(service.session) }
            .map { it.symbol }
            .toSet()

        function.valueParameters.forEach { parameter ->
            val default = parameter.defaultValue ?: return@forEach
            val source = service.sourceOf(parameter.source, marker)

            if (parameter.symbol in handled) {
                reporter.reportOn(source, ShuttleErrors.DEFAULTED_HANDLE, name, parameter.name)
            }

            if (default.reads(service.declaration.symbol, receiver, handled)) {
                reporter.reportOn(source, ShuttleErrors.DEFAULT_READS_HANDLE, name, parameter.name)
            }
        }
    }

    // Functions of the same receiver differing only by nullability would clash on the JVM, in
    // the server functions and in the direct calls. A nullable primitive is boxed, so it differs.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkErasure(service: CheckedService, functions: List<Served>) {
        val groups = functions.groupBy { served ->
            val erased = served.types.map { it.erasure(service.session) }
            listOf(served.function.name.asString()) + erased
        }

        // Exact duplicates are reported as server signature clashes.
        groups.values.forEach { erased ->
            erased.distinctBy { it.types }.drop(1).forEach { served ->
                reporter.reportOn(
                    service.sourceOf(served.function.source, served.marker),
                    ShuttleErrors.NULLABILITY_OVERLOAD,
                    functionName(served.receiver?.classId, served.function.name)
                )
            }
        }
    }

    // The class a type erases to on the JVM, a nullable primitive being boxed.
    private fun ConeKotlinType.erasure(session: FirSession): String {
        val type = fullyExpandedType(session)
        val classId = type.classId ?: return "?"
        val boxed = type.isMarkedNullable && classId in StandardClassIds.primitiveTypes

        return classId.asString() + if (boxed) "?" else ""
    }

    // Whether the expression reads the service, the receiver or one of the parameters.
    private fun FirExpression.reads(
        service: FirBasedSymbol<*>,
        receiver: FirBasedSymbol<*>?,
        parameters: Set<FirBasedSymbol<*>>
    ): Boolean {
        var reads = false

        accept(object : FirVisitorVoid() {

            override fun visitElement(element: FirElement) {
                val symbol = when (element) {
                    is FirThisReceiverExpression -> element.calleeReference.boundSymbol

                    is FirQualifiedAccessExpression -> {
                        element.calleeReference.toResolvedSymbol<FirBasedSymbol<*>>()
                    }

                    else -> null
                }

                val read = symbol == service || symbol == receiver || symbol in parameters

                if (symbol != null && read) {
                    reads = true
                }

                element.acceptChildren(this)
            }
        })

        return reads
    }

    private fun ConeKotlinType.holdsMarker(markers: List<ClassId>): Boolean {
        val arguments = (this as? ConeClassLikeType)?.typeArguments.orEmpty().mapNotNull { it.type }
        return classId in markers || arguments.any { it.holdsMarker(markers) }
    }
}

// A top-level program function hides a model of the same name, which programs build through its
// companion invoke: the explicitly imported function wins. The models it is likely called beside
// are those the service and its dependencies reach through their signatures, nested ones
// included, whatever their package, and those of the service's package.
internal object HiddenModelCheck : ServiceCheck {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(service: CheckedService) {
        val session = service.session
        val description = service.description
        val reached = description.reachedModels(session)
        val packageName = service.declaration.symbol.classId.packageFqName

        val functions = description.functions
            .filter { !it.operator && it.objectReceiver == null && it.kind == Regular }
            .map { it.name to service.sourceOf(it.source, it.marker) }

        val inlines = description.inlines
            .filter { !it.extension }
            .map { it.name to service.sourceOf(it.source) }

        (functions + inlines).forEach { (name, source) ->
            val program = ClientServiceNames.program(name)
            val local = ClassId(packageName, program)
            val candidates = reached.filter { it.shortClassName == program } + local
            val hidden = candidates.firstOrNull { it.isConstructible(session) } ?: return@forEach

            reporter.reportOn(source, ShuttleErrors.HIDDEN_MODEL, name.asString(), hidden)
        }
    }

    // The classes the signatures of a service and of its dependencies reach, nested ones
    // included. An inline function holds no model, its types have references.
    private fun ServiceDescription.reachedModels(session: FirSession): Set<ClassId> {
        val dependencies = dependencies.mapNotNull { dependency ->
            session.symbolProvider.getClassLikeSymbolByClassId(dependency)
                ?.serviceDescription(session)
        }

        val functions = (dependencies + this).flatMap { it.functions }
        val held = functions.flatMap { it.inputTypes(session) + it.outputTypes(session) }

        return held.mapTo(mutableSetOf()) { it.classId }
    }

    // A model with a twin programs build, like a program model or a function input.
    private fun ClassId.isConstructible(session: FirSession): Boolean {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(this) ?: return false
        return Twin.All.any { it.isConstructible && symbol.hasAnnotation(it.annotation, session) }
    }
}
