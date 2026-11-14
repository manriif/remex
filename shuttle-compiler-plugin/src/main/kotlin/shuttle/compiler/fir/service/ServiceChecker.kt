package shuttle.compiler.fir.service

import org.jetbrains.kotlin.KtSourceElement
import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirDeclarationChecker
import org.jetbrains.kotlin.fir.FirElement
import org.jetbrains.kotlin.fir.declarations.DirectDeclarationsAccess
import org.jetbrains.kotlin.fir.declarations.FirNamedFunction
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.expressions.FirExpression
import org.jetbrains.kotlin.fir.expressions.FirQualifiedAccessExpression
import org.jetbrains.kotlin.fir.expressions.FirThisReceiverExpression
import org.jetbrains.kotlin.fir.references.toResolvedSymbol
import org.jetbrains.kotlin.fir.symbols.FirBasedSymbol
import org.jetbrains.kotlin.fir.types.coneType
import org.jetbrains.kotlin.fir.types.isSomeFunctionType
import org.jetbrains.kotlin.fir.visitors.FirVisitorVoid
import org.jetbrains.kotlin.fir.declarations.getAnnotationByClassId
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.declarations.primaryConstructorIfAny
import org.jetbrains.kotlin.fir.symbols.SymbolInternals
import org.jetbrains.kotlin.fir.declarations.FirDeclarationOrigin
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirValueParameterSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.fir.types.isMarkedNullable
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.compiler.Kotlinx
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.adapter.KotlinBuiltins
import shuttle.compiler.fir.heldFields
import shuttle.compiler.fir.sealedInheritors
import shuttle.compiler.fir.adapter.TwinField
import shuttle.compiler.fir.adapter.FunctionOutputTwin
import shuttle.compiler.fir.adapter.KotlinCollections
import shuttle.compiler.fir.adapter.Twin
import shuttle.compiler.Shuttle.Annotation.Service as ServiceAnnotation

// The faults a service lists form a tree rooted in shuttle.fault.Throwable.
internal object ServiceChecker : FirDeclarationChecker<FirRegularClass>(Common) {

    private val Streams = Kotlinx.Coroutines.Flow.streams

    // A collection travels whole, its elements read like those of a flow.
    private val Collected = buildSet {
        addAll(KotlinCollections)
        add(StandardClassIds.Map)
    }

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(declaration: FirRegularClass) {
        val session = context.session
        val annotation = declaration.getAnnotationByClassId(ServiceAnnotation.classId, session)
            ?: return

        val service = declaration.symbol.serviceDescription(session) ?: return
        val models = service.faults.map { it.model }.toSet()

        service.faults.forEach { fault ->
            val symbol = session.symbolProvider.getClassLikeSymbolByClassId(fault.model)

            if (symbol?.hasAnnotation(Shuttle.Annotation.Fault.classId, session) != true) {
                reporter.reportOn(annotation.source, ServiceErrors.NOT_A_FAULT, fault.model)
                return@forEach
            }

            val parent = fault.parent ?: return@forEach
            val builtin = parent.packageFqName == Shuttle.Fault.fqn

            if (parent !in models && !builtin) {
                reporter.reportOn(
                    annotation.source,
                    ServiceErrors.FAULT_PARENT_NOT_LISTED,
                    fault.model,
                    parent
                )
            }
        }

        service.faults.groupBy { it.name }.filterValues { it.size > 1 }.keys.forEach { name ->
            reporter.reportOn(annotation.source, ServiceErrors.DUPLICATE_FAULT_NAME, name)
        }

        service.declaredComposites.keys.forEach { type ->
            val ancestor = session.ancestorMapper(type, service.composites) ?: return@forEach
            reporter.reportOn(annotation.source, ServiceErrors.COMPOSITE_SUBTYPE, type, ancestor)
        }

        val markers = service.declaredResources + service.declaredHandles

        markers.groupBy { it.shortClassName }.filterValues { it.size > 1 }.keys.forEach { name ->
            reporter.reportOn(annotation.source, ServiceErrors.MARKER_INTERFACE_CLASH, name)
        }

        service.functions.forEach { function ->
            checkStreams(function, annotation.source, session)
            checkComposites(function, service.composites, annotation.source, session)
            checkHandles(function, service.resources, annotation.source, session)
            checkServerHandles(function, service.handles, annotation.source, session)
        }

        checkReceivers(service, annotation.source, session)
        checkOperators(service, annotation.source, session)
        checkFlows(service, annotation.source, session)
        checkLambdas(service, annotation.source, session)
        checkFlowSignatures(declaration.symbol, annotation.source, session)
        checkInlines(service, annotation.source, session)
        checkHiddenModels(service, declaration.symbol.classId, annotation.source, session)
        checkDefaults(declaration, service)

        service.declaredComposites.forEach { (type, mapper) ->
            if (!mapper.maps(type, session)) {
                reporter.reportOn(annotation.source, ServiceErrors.INVALID_MAPPER, type, mapper)
            }
        }
    }

    // Only an inline function may be generic, nothing else crosses the wire without a concrete
    // type. A default runs on the side leaving its parameter out: the client of a direct call, or
    // the server of a program. Neither holds the service, nor a resource or handle as declared.
    // The members of the markers declared in this module are checked too, their marker being
    // their receiver.
    @OptIn(DirectDeclarationsAccess::class, SymbolInternals::class)
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkDefaults(declaration: FirRegularClass, service: ServiceDescription) {
        val markers = service.resources + service.handles
        val functions = declaration.declarations.filterIsInstance<FirNamedFunction>()

        functions.forEach { function ->
            val inline = function.hasAnnotation(Shuttle.Annotation.Inline.classId, context.session)

            if (function.typeParameters.isNotEmpty() && !inline) {
                reporter.reportOn(
                    function.source,
                    ServiceErrors.GENERIC_OUTSIDE_INLINE,
                    function.name
                )
            }

            val receiver = function.receiverParameter
                ?.takeIf { it.typeRef.coneType.holdsMarker(markers) }
                ?.symbol

            checkDefaults(function, declaration.symbol, receiver, markers)
        }

        val sourceMarkers = markers
            .mapNotNull { context.session.symbolProvider.getClassLikeSymbolByClassId(it) }
            .filterIsInstance<FirRegularClassSymbol>()
            .filter { it.origin == FirDeclarationOrigin.Source }
            .distinct()

        // A marker member and an extension of the service body on its marker are both server
        // functions taking the marker.
        val members = sourceMarkers.flatMap { marker ->
            val members = marker.fir.declarations.filterIsInstance<FirNamedFunction>()

            members.forEach { function ->
                checkDefaults(function, declaration.symbol, marker, markers)
            }

            members.map { it to marker.classId.constructClassLikeType() }
        }

        checkErasure(functions.map { it to it.receiverParameter?.typeRef?.coneType } + members)
    }

    // Functions of the same receiver differing only by nullability would clash on the JVM, in
    // the server functions and in the direct calls. A nullable primitive is boxed, so it differs.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkErasure(functions: List<Pair<FirNamedFunction, ConeKotlinType?>>) {
        val groups = functions.groupBy { (function, receiver) ->
            val types = listOfNotNull(receiver) + function.valueParameters.map {
                it.returnTypeRef.coneType
            }

            listOf(function.name.asString()) + types.map { it.erasure(context.session) }
        }

        // Exact duplicates are reported as server signature clashes.
        groups.values.forEach { erased ->
            val clashing = erased.distinctBy { (function, receiver) ->
                listOfNotNull(receiver) + function.valueParameters.map { it.returnTypeRef.coneType }
            }

            clashing.drop(1).forEach { (function, _) ->
                reporter.reportOn(
                    function.source,
                    ServiceErrors.NULLABILITY_OVERLOAD,
                    function.name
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

    // A default may read neither the service, nor a receiver holding a marker, nor a parameter
    // holding one.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkDefaults(
        function: FirNamedFunction,
        service: FirBasedSymbol<*>,
        receiver: FirBasedSymbol<*>?,
        markers: List<ClassId>
    ) {
        // A lambda holding a marker defaults to null, which reads nothing.
        val handled = function.valueParameters
            .filter { it.returnTypeRef.coneType.holdsMarker(markers) }
            .filter { !it.returnTypeRef.coneType.isSomeFunctionType(context.session) }
            .map { it.symbol }
            .toSet()

        function.valueParameters.filter { it.defaultValue != null }.forEach { parameter ->
            if (parameter.symbol in handled) {
                reporter.reportOn(
                    parameter.source,
                    ServiceErrors.DEFAULTED_HANDLE,
                    function.name,
                    parameter.name
                )
            }

            if (parameter.defaultValue!!.reads(service, receiver, handled)) {
                reporter.reportOn(
                    parameter.source,
                    ServiceErrors.DEFAULT_READS_HANDLE,
                    function.name,
                    parameter.name
                )
            }
        }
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

    // An object mapping the composite to a builtin or to a @FunctionTransfer model.
    private fun ClassId.maps(type: ClassId, session: FirSession): Boolean {
        val mapper = session.symbolProvider.getClassLikeSymbolByClassId(this) as? FirClassSymbol<*>
            ?: return false

        val supertype = mapper.resolvedSuperTypes.firstOrNull { supertype ->
            supertype.classId == Shuttle.Adapter.Mapper.classId
        } ?: return false

        val (mapped, transfer) = supertype.typeArguments.map { it.type?.classId }

        val transferable = transfer in KotlinBuiltins || transfer?.let { classId ->
            session.symbolProvider.getClassLikeSymbolByClassId(classId)
                ?.hasAnnotation(Shuttle.Annotation.FunctionTransfer.classId, session)
        } == true

        return mapper.classKind == ClassKind.OBJECT && mapped == type && transferable
    }

    // Extensions and properties need a receiver, which cannot be left out. Shuttle closes
    // resources itself. The server takes the receiver as a first parameter named receiver, so a
    // declaration cannot use that name, nor take the same parameters as another of its name.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkReceivers(
        service: ServiceDescription,
        source: KtSourceElement?,
        session: FirSession
    ) {
        val close = ServiceNames.close

        service.functions.forEach { function ->
            val receiver = function.receiver
            val signature = function.signature

            if (receiver != null && receiver in service.resources && function.name == close) {
                reporter.reportOn(source, ServiceErrors.RESOURCE_CLOSE_FUNCTION, receiver)
            }

            val named = signature.parameters.any { (name, _) -> name == ServiceNames.receiver }

            if (signature.receiver != null && named) {
                reporter.reportOn(source, ServiceErrors.RECEIVER_PARAMETER, function.name)
            }
        }

        service.functions
            .filter { it.signature.receiver != null || !it.signature.property }
            .groupBy { it.signature.serverParameters }
            .filterValues { it.size > 1 }
            .forEach { (_, functions) ->
                val name = functions.first().name
                reporter.reportOn(source, ServiceErrors.SERVER_SIGNATURE_CLASH, name)
            }
    }

    // The name and parameter types the server implements a function with, its receiver first.
    private val SignatureFunction.serverParameters: List<String>
        get() = listOf(name.asString()) +
                listOfNotNull(receiver?.canonical) +
                parameters.map { (_, type) -> type.canonical }

    // A top-level program function hides a model of the same name, which programs build through
    // its companion invoke: the explicitly imported function wins. The models it is likely
    // called beside are those the service and its dependencies reach through their signatures,
    // nested ones included, whatever their package, and those of the service's package.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkHiddenModels(
        service: ServiceDescription,
        serviceId: ClassId,
        source: KtSourceElement?,
        session: FirSession
    ) {
        val functions = service.functions
            .filter { !it.operator && it.objectReceiver == null && it.kind == Regular }
            .map { it.name }

        val inlines = service.inlines.filter { !it.extension }.map { it.name }
        val reached = service.reachedModels(session)

        (functions + inlines).forEach { name ->
            val program = ClientServiceNames.program(name)
            val local = ClassId(serviceId.packageFqName, program)
            val candidates = reached.filter { it.shortClassName == program } + local
            val hidden = candidates.firstOrNull { it.isConstructible(session) } ?: return@forEach

            reporter.reportOn(source, ServiceErrors.HIDDEN_MODEL, name, hidden)
        }
    }

    // The classes the signatures of a service and of its dependencies reach, nested ones included.
    private fun ServiceDescription.reachedModels(session: FirSession): Set<ClassId> {
        val dependencies = dependencies.mapNotNull { dependency ->
            session.symbolProvider.getClassLikeSymbolByClassId(dependency)
                ?.serviceDescription(session)
        }

        val types = (dependencies + this).flatMap { service ->
            val functions = service.functions.flatMap { listOf(it.input, it.output) }

            val inlines = service.inlines.flatMap { inline ->
                val lambdas = inline.lambdas.flatMap { it.values.orEmpty() }
                val values = inline.values.orEmpty() + lambdas

                values.map { it.type } + inline.output + inline.lambdas.map { it.output }
            }

            functions + inlines
        }

        // A synthesized model is written in the client module, its fields are read from the
        // signature.
        val synthesized = (dependencies + this).flatMap { service ->
            service.functions.flatMap { function ->
                val models = listOfNotNull(function.models?.input, function.models?.output)
                models.flatMap { model -> model.fields.map { it.second } }
            }
        }

        val reached = mutableSetOf<ClassId>()
        types.filterIsInstance<ServiceType.Model>().forEach { it.model.reach(session, reached) }
        synthesized.forEach { it.reach(session, reached) }

        return reached
    }

    // The class, then the classes its primary constructor reaches, type arguments included.
    private fun ClassId.reach(session: FirSession, reached: MutableSet<ClassId>) {
        if (this in KotlinBuiltins || !reached.add(this)) {
            return
        }

        heldTypes(session).forEach { it.reach(session, reached) }
    }

    private fun ConeClassLikeType.reach(session: FirSession, reached: MutableSet<ClassId>) {
        lookupTag.classId.reach(session, reached)

        typeArguments.mapNotNull { it.type?.fullyExpandedType(session) as? ConeClassLikeType }
            .forEach { it.reach(session, reached) }
    }

    // A model with a twin programs build, like a program model or a function input.
    private fun ClassId.isConstructible(session: FirSession): Boolean {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(this) ?: return false
        return Twin.All.any { it.isConstructible && symbol.hasAnnotation(it.annotation, session) }
    }

    // An operator extension follows the Kotlin operator of its name.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkOperators(
        service: ServiceDescription,
        source: KtSourceElement?,
        session: FirSession
    ) {
        service.functions.filter { it.operator }.forEach { function ->
            val name = function.name.asString()
            val arguments = function.arguments(session)

            val problem = when {
                function.kind != Extension -> "must be listed in extensions"
                name !in Operators -> "is not one of ${Operators.joinToString()}"
                name in UnaryOperators && arguments != 0 -> "takes its receiver only"
                name in BinaryOperators && arguments != 1 -> "takes its receiver and one argument"
                name == "get" && arguments < 1 -> "takes its receiver and at least one argument"
                name == "compareTo" && function.output.builtin != StandardClassIds.Int ->
                    "must output Int"

                name == "contains" && function.output.builtin != StandardClassIds.Boolean ->
                    "must output Boolean"

                else -> null
            }

            if (problem != null) {
                reporter.reportOn(source, ServiceErrors.INVALID_OPERATOR, function.name, problem)
            }
        }
    }

    // A flow function emits into the collector its input model ends with, then returns nothing.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkFlows(
        service: ServiceDescription,
        source: KtSourceElement?,
        session: FirSession
    ) {
        service.functions.filter { it.flow }.forEach { function ->
            val fields = function.inputFields(session)
            val collector = fields.lastOrNull()?.takeIf { !it.isMarkedNullable }

            val element = collector?.takeIf { it.classId == Kotlinx.Coroutines.Flow.flowCollector }
                ?.typeArguments?.singleOrNull()?.type?.fullyExpandedType() as? ConeClassLikeType

            val problem = when {
                function.kind != Regular && function.kind != Extension ->
                    "must be listed in functions or extensions"

                function.operator -> "cannot be an operator"
                function.output != None -> "must output Unit, programs get the flow it emits"
                element == null -> "must take an input model ending with a FlowCollector"

                FunctionOutputTwin.element(element, session) !is TwinField.Mapped ->
                    "must emit a type a function can output"

                function.kind == Extension && fields.size < 2 ->
                    "must take its receiver before its collector"

                else -> null
            }

            if (problem != null) {
                reporter.reportOn(source, ServiceErrors.INVALID_FLOW, function.name, problem)
            }
        }
    }

    // A lambda is a trailing parameter of a function, like a Kotlin trailing lambda. The server
    // calls it while the function runs, so it takes values the function could return, at most
    // 22, and gives a result the function could take. Its receiver is a marker, which programs
    // get as a context. Only programs pass lambdas.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkLambdas(
        service: ServiceDescription,
        source: KtSourceElement?,
        session: FirSession
    ) {
        val markers = service.resources + service.handles

        service.functions.forEach { function ->
            val signature = function.signature
            val lambdas = signature.lambdas.map { it.second }
            val values = lambdas.flatMap { it.arguments.dropLast(1) }
            val results = lambdas.map { it.arguments.last() }

            fun crosses(type: SignatureType) = FunctionOutputTwin.field(
                type.wire(service.resources, service.handles),
                session
            ) is TwinField.Mapped

            val problem = when {
                signature.values.any { it.second.holdsLambda } ->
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

                results.any { !it.isLambdaResult(service) } ->
                    "takes a lambda whose result is a resource, nullable or generic"

                else -> null
            }

            if (problem != null) {
                reporter.reportOn(source, ServiceErrors.UNSUPPORTED_LAMBDA, function.name, problem)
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

    // A function returning a flow runs it when collected, so it does not suspend, like in Kotlin.
    // An absent flow is an empty one. Flows are cold, so a hot one is never declared.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkFlowSignatures(
        service: FirRegularClassSymbol,
        source: KtSourceElement?,
        session: FirSession
    ) {
        service.signatureFunctions(session, markers = emptyList()).forEach { function ->
            val output = function.output

            val problem = when {
                output.classId == Kotlinx.Coroutines.Flow.flow && output.nullable ->
                    "cannot return a nullable Flow, an empty one stands for no element"

                function.flow && function.suspend ->
                    "must not suspend, its flow runs when it is collected"

                else -> null
            }

            if (problem != null) {
                reporter.reportOn(source, ServiceErrors.INVALID_FLOW, function.name, problem)
            }

            val parameters = function.parameters.map { it.second }
            val types = listOfNotNull(function.receiver, output) + parameters
            val hot = Kotlinx.Coroutines.Flow.hot.toList()

            if (types.any { it.holdsMarker(hot) }) {
                reporter.reportOn(source, ServiceErrors.HOT_FLOW, function.name)
            }
        }
    }

    // An inline extension needs a receiver. Every type needs a reference in programs.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkInlines(
        service: ServiceDescription,
        source: KtSourceElement?,
        session: FirSession
    ) {
        service.inlines.forEach { inline ->
            val supported = inline.values != null &&
                    inline.output.isInlineOutput &&
                    inline.lambdas.all { it.values != null && it.output.isInlineOutput }

            if (!supported) {
                reporter.reportOn(source, ServiceErrors.UNSUPPORTED_INLINE_TYPE, inline.name)
            }
        }
    }

    // The fields of a model input, in order. Any other input has none.
    private fun ServiceType.fields(session: FirSession): List<FirValueParameterSymbol> {
        val model = (this as? ServiceType.Model)?.model ?: return emptyList()
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(model) as? FirClassSymbol<*>

        return symbol?.primaryConstructorIfAny(session)?.valueParameterSymbols.orEmpty()
    }

    // The arguments an extension takes after its receiver, the first field of its input model.
    private fun ServiceFunction.arguments(session: FirSession): Int = when (input) {
        is ServiceType.Model -> (inputFields(session).size - 1).coerceAtLeast(0)
        else -> 0
    }

    // The field types of a model input, in order. A synthesized model is read from the signature,
    // since it is written in the client module.
    private fun ServiceFunction.inputFields(session: FirSession): List<ConeClassLikeType> =
        models?.input?.fields?.map { it.second } ?: input.fieldTypes(session)

    // The types a value of the input or output may hold, the fields of every sealed case included.
    private fun ServiceFunction.heldInputTypes(session: FirSession): List<ConeClassLikeType> =
        models?.input?.fields?.map { it.second } ?: input.heldTypes(session)

    private fun ServiceFunction.heldOutputTypes(session: FirSession): List<ConeClassLikeType> =
        models?.output?.fields?.map { it.second } ?: output.heldTypes(session)

    private fun ServiceType.heldTypes(session: FirSession): List<ConeClassLikeType> =
        (this as? ServiceType.Model)?.model?.heldTypes(session).orEmpty()

    private fun ClassId.heldTypes(session: FirSession): List<ConeClassLikeType> =
        heldFields(session)
            .mapNotNull { it.resolvedReturnType.fullyExpandedType(session) as? ConeClassLikeType }

    private fun ServiceType.fieldTypes(session: FirSession): List<ConeClassLikeType> =
        (this as? ServiceType.Model)?.model?.fieldTypes(session).orEmpty()

    private val ServiceType.builtin: ClassId?
        get() = (this as? ServiceType.Builtin)?.value

    private fun ClassId.fieldTypes(session: FirSession): List<ConeClassLikeType> {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(this) as? FirClassSymbol<*>

        return symbol?.primaryConstructorIfAny(session)?.valueParameterSymbols.orEmpty()
            .mapNotNull { it.resolvedReturnType.fullyExpandedType(session) as? ConeClassLikeType }
    }

    // Streams in an input are collected or emitted to, which suspends.
    // A collection comes whole, so its elements hold no stream. The element of a flow may hold
    // flows, opened from it.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkStreams(
        function: ServiceFunction,
        source: KtSourceElement?,
        session: FirSession
    ) {
        val fields = function.heldInputTypes(session)
        val streams = fields.streams(session)

        if (streams.isNotEmpty() && !function.suspend) {
            reporter.reportOn(source, ServiceErrors.STREAM_INPUT_NOT_SUSPEND, function.name)
        }

        val collected = fields.streams(session, Collected)
        val nested = collected.any { it.classId.streams(session).isNotEmpty() }

        if (nested) {
            reporter.reportOn(source, ServiceErrors.NESTED_STREAM_INPUT, function.name)
        }
    }

    // The twins of a model carry the mapper of each composite field, found in their module.
    // The server maps a composite only with the service's own composites and its dependencies'.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkComposites(
        function: ServiceFunction,
        composites: Map<ClassId, ClassId>,
        source: KtSourceElement?,
        session: FirSession
    ) {
        val models = function.models?.let { models ->
            val fields = listOfNotNull(models.input, models.output).flatMap { it.fields }
            fields.flatMap { it.second.classIds() }
        } ?: listOf(function.input, function.output)
            .filterIsInstance<ServiceType.Model>()
            .map { it.model }

        val visited = mutableSetOf<ClassId>()
        val mapped = models.flatMap { it.mappedComposites(session, visited) }.distinct()

        // An enum or a sealed hierarchy of objects no composite maps needs no declaration, nor does
        // a subtype of a declared composite.
        val undeclared = mapped.filter { (type, mapper) ->
            val declared = composites[type] ?: session.ancestorMapper(type, composites)
            !mapper.isAutomaticMapper && declared != mapper
        }

        undeclared.forEach { (type, mapper) ->
            reporter.reportOn(
                source,
                ServiceErrors.UNDECLARED_COMPOSITE,
                function.name,
                type,
                mapper
            )
        }
    }

    // A handle names the marker of a resource the service or its dependencies declare.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkHandles(
        function: ServiceFunction,
        resources: List<ClassId>,
        source: KtSourceElement?,
        session: FirSession
    ) {
        val visited = mutableSetOf<ClassId>()

        val markers = (function.heldInputTypes(session) + function.heldOutputTypes(session))
            .flatMap { it.handledResources(session, visited, Shuttle.Resource.handle) }
            .distinct()

        markers.filter { it !in resources }.forEach { marker ->
            reporter.reportOn(source, ServiceErrors.UNDECLARED_RESOURCE, function.name, marker)
        }
    }

    // Every server handle a function passes in a model stands for a handle of the service.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkServerHandles(
        function: ServiceFunction,
        handles: List<ClassId>,
        source: KtSourceElement?,
        session: FirSession
    ) {
        val visited = mutableSetOf<ClassId>()

        val markers = (function.heldInputTypes(session) + function.heldOutputTypes(session))
            .flatMap { it.handledResources(session, visited, Shuttle.Handle.serverHandle) }
            .distinct()

        markers.filter { it !in handles }.forEach { marker ->
            reporter.reportOn(source, ServiceErrors.UNDECLARED_HANDLE, function.name, marker)
        }
    }

    // The markers of the resource handles, or of the server handles, a model and its nested
    // models hold, in flows too.
    private fun ClassId.handledResources(
        session: FirSession,
        visited: MutableSet<ClassId>,
        handle: ClassId = Shuttle.Resource.handle
    ): List<ClassId> {
        if (this in KotlinBuiltins || !visited.add(this)) {
            return emptyList()
        }

        return heldFields(session).flatMap {
            it.resolvedReturnType.handledResources(session, visited, handle)
        }
    }

    private fun ConeKotlinType.handledResources(
        session: FirSession,
        visited: MutableSet<ClassId>,
        handle: ClassId
    ): List<ClassId> {
        val type = fullyExpandedType(session) as? ConeClassLikeType ?: return emptyList()
        val arguments = type.typeArguments.mapNotNull { it.type }

        if (type.classId == handle) {
            return arguments.mapNotNull { it.classId }
        }

        return type.classId.handledResources(session, visited, handle) +
                arguments.flatMap { it.handledResources(session, visited, handle) }
    }

    // The composites the twins of a model and of its nested models map, with their mapper.
    // A class without a twin, like a builtin or a composite, maps nothing itself.
    private fun ClassId.mappedComposites(
        session: FirSession,
        visited: MutableSet<ClassId>
    ): List<Pair<ClassId, ClassId>> {
        if (!visited.add(this)) {
            return emptyList()
        }

        val twin = TwinNames.firstNotNullOfOrNull { name ->
            session.symbolProvider.getClassLikeSymbolByClassId(createNestedClassId(name))
                    as? FirClassSymbol<*>
        } ?: return emptyList()

        val model = session.symbolProvider.getClassLikeSymbolByClassId(this) as? FirClassSymbol<*>
        val own = twin.primaryConstructorIfAny(session)?.valueParameterSymbols.orEmpty()
            .flatMap { it.resolvedReturnType.composites() }

        val nested = model?.primaryConstructorIfAny(session)?.valueParameterSymbols.orEmpty()
            .flatMap { it.resolvedReturnType.fullyExpandedType(session).classIds() }
            .plus(model?.sealedInheritors(session).orEmpty())
            .flatMap { it.mappedComposites(session, visited) }

        return own + nested
    }

    // CompositeReference<Type, Mapper> in a twin field type, its type arguments included.
    private fun ConeKotlinType.composites(): List<Pair<ClassId, ClassId>> {
        val arguments = (this as? ConeClassLikeType)?.typeArguments.orEmpty()
            .mapNotNull { it.type }

        if (classId == Shuttle.Reference.composite) {
            val (type, mapper) = arguments.map { it.classId }
            return listOfNotNull(type?.let { mapper?.let { type to mapper } })
        }

        return arguments.flatMap { it.composites() }
    }

    // The class of a type and of its type arguments, like Flow<Model>.
    private fun ConeKotlinType.classIds(): List<ClassId> {
        val arguments = (this as? ConeClassLikeType)?.typeArguments.orEmpty()
            .mapNotNull { it.type }

        return listOfNotNull(classId) + arguments.flatMap { it.classIds() }
    }

    // The element types of the streams of these kinds a model holds, its nested models included.
    // A model reached twice, through a cycle, holds nothing more.
    private fun ClassId.streams(
        session: FirSession,
        kinds: Set<ClassId> = Streams,
        visited: MutableSet<ClassId> = mutableSetOf()
    ): List<ConeClassLikeType> {
        if (!visited.add(this)) {
            return emptyList()
        }

        return heldTypes(session).streams(session, kinds, visited)
    }

    private fun List<ConeClassLikeType>.streams(
        session: FirSession,
        kinds: Set<ClassId> = Streams,
        visited: MutableSet<ClassId> = mutableSetOf()
    ): List<ConeClassLikeType> {
        return flatMap { type ->
            val element = type.typeArguments.singleOrNull()?.type as? ConeClassLikeType

            when (type.classId) {
                in kinds -> listOfNotNull(element)
                in KotlinBuiltins -> emptyList()

                // The elements of a flow are searched like its fields.
                Kotlinx.Coroutines.Flow.flow -> {
                    listOfNotNull(element).streams(session, kinds, visited)
                }

                else -> type.classId.streams(session, kinds, visited)
            }
        }
    }
}

private val UnaryOperators = setOf("unaryPlus", "unaryMinus", "not")
private val BinaryOperators = setOf("plus", "minus", "times", "div", "rem", "compareTo", "contains")

private val Operators = buildSet {
    addAll(UnaryOperators)
    addAll(BinaryOperators)
    add("get")
}

private val TwinNames = listOf(
    Shuttle.Adapter.importName,
    Shuttle.Adapter.exportName,
    Shuttle.Adapter.transferName
)
