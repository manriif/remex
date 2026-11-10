package shuttle.compiler.fir.service

import org.jetbrains.kotlin.KtSourceElement
import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirDeclarationChecker
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.declarations.getAnnotationByClassId
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.declarations.primaryConstructorIfAny
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirValueParameterSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.compiler.Kotlinx
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.adapter.KotlinBuiltins
import shuttle.compiler.fir.adapter.KotlinCollections
import shuttle.compiler.fir.adapter.Twin
import shuttle.compiler.Shuttle.Annotation.Service as ServiceAnnotation

// The faults a service lists form a tree rooted in shuttle.fault.Throwable.
internal object ServiceChecker : FirDeclarationChecker<FirRegularClass>(Common) {

    private val Streams = setOf(
        Kotlinx.Coroutines.Flow.flow,
        Kotlinx.Coroutines.Flow.flowCollector
    )

    // A collection travels whole, its elements read like those of a flow.
    private val Streamed = buildSet {
        addAll(this@ServiceChecker.Streams)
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

        service.functions.forEach { function ->
            checkStreams(function, annotation.source, session)
            checkComposites(function, service.composites, annotation.source, session)
            checkHandles(function, service.resources, annotation.source, session)
            checkServerHandles(function, service.handles, annotation.source, session)
        }

        checkReceivers(service, annotation.source, session)
        checkFactories(service, annotation.source, session)
        checkOperators(service, annotation.source, session)
        checkFlows(service, annotation.source, session)
        checkInlines(service, annotation.source, session)
        checkGenerics(service, annotation.source, session)
        checkHiddenModels(service, declaration.symbol.classId, annotation.source, session)

        service.declaredComposites.forEach { (type, mapper) ->
            if (!mapper.maps(type, session)) {
                reporter.reportOn(annotation.source, ServiceErrors.INVALID_MAPPER, type, mapper)
            }
        }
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
    // resources itself.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkReceivers(
        service: ServiceDescription,
        source: KtSourceElement?,
        session: FirSession
    ) {
        val close = ServiceNames.close

        service.functions.forEach { function ->
            val receiver = function.receiver
            val first = function.input.fields(session).firstOrNull()
            val extension = function.kind == Extension && function.objectReceiver == null

            if (extension && first?.hasDefaultValue == true) {
                reporter.reportOn(source, ServiceErrors.DEFAULTED_RECEIVER, function.name)
            }

            if (receiver == null && (function.kind == Extension || function.kind == Property)) {
                reporter.reportOn(source, ServiceErrors.MISSING_RECEIVER, function.name)
            }

            val named = function.namedReceiver

            if (named != null && (function.kind != Extension || function.objectReceiver != named)) {
                reporter.reportOn(source, ServiceErrors.INVALID_RECEIVER, function.name)
            }

            if (receiver != null && receiver in service.resources && function.name == close) {
                reporter.reportOn(source, ServiceErrors.RESOURCE_CLOSE_FUNCTION, receiver)
            }
        }
    }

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
                listOf(inline.input, inline.output) +
                        inline.lambdas.flatMap { listOf(it.input, it.output) }
            }

            functions + inlines
        }

        val reached = mutableSetOf<ClassId>()
        types.filterIsInstance<ServiceType.Model>().forEach { it.model.reach(session, reached) }

        return reached
    }

    // The class, then the classes its primary constructor reaches, type arguments included.
    private fun ClassId.reach(session: FirSession, reached: MutableSet<ClassId>) {
        if (this in KotlinBuiltins || !reached.add(this)) {
            return
        }

        fieldTypes(session).forEach { it.reach(session, reached) }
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

    // Factories are called on the companion of the composite they create, so they output it.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkFactories(
        service: ServiceDescription,
        source: KtSourceElement?,
        session: FirSession
    ) {
        val factories = service.functions.mapNotNull { function ->
            (function.kind as? Factory)?.let { function to it.composite }
        }

        factories.map { it.second }.distinct().filter { !it.hasCompanion(session) }.forEach {
            reporter.reportOn(source, ServiceErrors.MISSING_COMPANION, it)
        }

        factories.forEach { (function, composite) ->
            if ((function.output as? ServiceType.Composite)?.type != composite) {
                reporter.reportOn(
                    source,
                    ServiceErrors.INVALID_FACTORY_OUTPUT,
                    function.name,
                    composite
                )
            }
        }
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
            val arguments = function.input.arguments(session)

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
            val input = function.input as? ServiceType.Model
            val fields = input?.model?.fieldTypes(session).orEmpty()
            val collector = fields.lastOrNull()?.takeIf { !it.isMarkedNullable }

            val element = collector?.takeIf { it.classId == Kotlinx.Coroutines.Flow.flowCollector }
                ?.typeArguments?.singleOrNull()?.type?.fullyExpandedType() as? ConeClassLikeType

            val problem = when {
                function.kind != Regular && function.kind != Extension ->
                    "must be listed in functions or extensions"

                function.operator -> "cannot be an operator"
                function.output != None -> "must output Unit, programs get the flow it emits"
                element == null || element.classId !in KotlinBuiltins || element.isMarkedNullable ->
                    "must take an input model ending with a FlowCollector of a builtin"

                function.kind == Extension && fields.size < 2 ->
                    "must take its receiver before its collector"

                else -> null
            }

            if (problem != null) {
                reporter.reportOn(source, ServiceErrors.INVALID_FLOW, function.name, problem)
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
            if (inline.extension && inline.receiver == null) {
                reporter.reportOn(source, ServiceErrors.MISSING_RECEIVER, inline.name)
            }

            val supported = inline.input.inlineValues(service, session) != null &&
                    inline.output.isInlineOutput &&
                    inline.lambdas.all { lambda ->
                        lambda.input.inlineValues(service, session) != null &&
                                lambda.output.isInlineOutput
                    }

            if (!supported) {
                reporter.reportOn(source, ServiceErrors.UNSUPPORTED_INLINE_TYPE, inline.name)
            }

            // An inline function runs as program code, where a Kotlin default cannot apply.
            inline.input.fields(session).filter { it.hasDefaultValue }.forEach { field ->
                reporter.reportOn(
                    source,
                    ServiceErrors.DEFAULTED_INLINE_FIELD,
                    inline.name,
                    field.name
                )
            }
        }
    }

    // The fields of a model input, in order. Any other input has none.
    private fun ServiceType.fields(session: FirSession): List<FirValueParameterSymbol> {
        val model = (this as? ServiceType.Model)?.model ?: return emptyList()
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(model) as? FirClassSymbol<*>

        return symbol?.primaryConstructorIfAny(session)?.valueParameterSymbols.orEmpty()
    }

    // A function crosses the wire, which needs concrete types.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkGenerics(
        service: ServiceDescription,
        source: KtSourceElement?,
        session: FirSession
    ) {
        service.functions.forEach { function ->
            val types = listOf(function.input, function.output)

            val generic = types.any { type ->
                val fields = (type as? ServiceType.Model)?.model?.fieldTypes(session).orEmpty()
                type.isGeneric || fields.any { it.classId == Shuttle.Annotation.AnyValue.classId }
            }

            if (generic) {
                reporter.reportOn(source, ServiceErrors.GENERIC_OUTSIDE_INLINE, function.name)
            }
        }
    }

    // The arguments an extension takes after its receiver, the first field of its input model.
    private fun ServiceType.arguments(session: FirSession): Int = when (this) {
        is ServiceType.Model -> (model.fieldTypes(session).size - 1).coerceAtLeast(0)
        else -> 0
    }

    private val ServiceType.builtin: ClassId?
        get() = (this as? ServiceType.Builtin)?.value

    private fun ClassId.fieldTypes(session: FirSession): List<ConeClassLikeType> {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(this) as? FirClassSymbol<*>

        return symbol?.primaryConstructorIfAny(session)?.valueParameterSymbols.orEmpty()
            .mapNotNull { it.resolvedReturnType.fullyExpandedType(session) as? ConeClassLikeType }
    }

    private fun ClassId.hasCompanion(session: FirSession): Boolean {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(this)
        return (symbol as? FirRegularClassSymbol)?.resolvedCompanionObjectSymbol != null
    }

    // Streams in an input are collected or emitted to, which suspends.
    // A stream cannot be held by the element of a stream or a collection, while a collection can.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkStreams(
        function: ServiceFunction,
        source: KtSourceElement?,
        session: FirSession
    ) {
        val input = function.input as? ServiceType.Model ?: return
        val streams = input.model.streams(session)

        if (streams.isNotEmpty() && !function.suspend) {
            reporter.reportOn(source, ServiceErrors.STREAM_INPUT_NOT_SUSPEND, function.name)
        }

        val streamed = input.model.streams(session, Streamed)
        val nested = streamed.any { it.classId.streams(session).isNotEmpty() }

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
        val models = listOf(function.input, function.output)
            .filterIsInstance<ServiceType.Model>()
            .map { it.model }

        val visited = mutableSetOf<ClassId>()
        val mapped = models.flatMap { it.mappedComposites(session, visited) }.distinct()

        val undeclared = mapped.filter { (type, mapper) -> composites[type] != mapper }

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

        val markers = listOf(function.input, function.output)
            .filterIsInstance<ServiceType.Model>()
            .flatMap { it.model.handledResources(session, visited) }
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

        val markers = listOf(function.input, function.output)
            .filterIsInstance<ServiceType.Model>()
            .flatMap { it.model.handledResources(session, visited, Shuttle.Handle.serverHandle) }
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

        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(this) as? FirClassSymbol<*>
        val parameters = symbol?.primaryConstructorIfAny(session)?.valueParameterSymbols.orEmpty()

        return parameters.flatMap {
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

        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(this) as? FirClassSymbol<*>
            ?: return emptyList()

        val types = symbol.primaryConstructorIfAny(session)?.valueParameterSymbols.orEmpty()
            .mapNotNull { it.resolvedReturnType.fullyExpandedType(session) as? ConeClassLikeType }

        return types.flatMap { type ->
            val element = type.typeArguments.singleOrNull()?.type as? ConeClassLikeType

            when (type.classId) {
                in kinds -> listOfNotNull(element)
                in KotlinBuiltins -> emptyList()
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
