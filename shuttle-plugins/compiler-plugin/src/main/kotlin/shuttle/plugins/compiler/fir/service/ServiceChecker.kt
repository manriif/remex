package shuttle.plugins.compiler.fir.service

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
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.ClassId
import shuttle.plugins.compiler.Kotlinx
import shuttle.plugins.compiler.Shuttle
import shuttle.plugins.compiler.Shuttle.Annotation.Service as ServiceAnnotation
import shuttle.plugins.compiler.fir.adapter.KotlinBuiltins

// The faults a service lists form a tree rooted in shuttle.fault.Throwable.
internal object ServiceChecker : FirDeclarationChecker<FirRegularClass>(Common) {

    private val Streams = setOf(
        Kotlinx.Coroutines.Flow.flow,
        Kotlinx.Coroutines.Flow.flowCollector
    )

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
        }

        checkReceivers(service, annotation.source)
        checkFactories(service, annotation.source, session)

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

    // Extensions and properties need a receiver. Shuttle closes resources itself.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkReceivers(service: ServiceDescription, source: KtSourceElement?) {
        val close = ServiceNames.close

        service.functions.forEach { function ->
            val receiver = function.receiver

            if (receiver == null && (function.kind == Extension || function.kind == Property)) {
                reporter.reportOn(source, ServiceErrors.MISSING_RECEIVER, function.name)
            }

            if (receiver != null && receiver in service.resources && function.name == close) {
                reporter.reportOn(source, ServiceErrors.RESOURCE_CLOSE_FUNCTION, receiver)
            }
        }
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

    private fun ClassId.hasCompanion(session: FirSession): Boolean {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(this)
        return (symbol as? FirRegularClassSymbol)?.resolvedCompanionObjectSymbol != null
    }

    // Streams in an input are collected or emitted to, which suspends.
    // Streams nested in the elements of a stream are not supported yet.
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

        val nested = streams.any { it.classId.streams(session).isNotEmpty() }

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

    // The markers of the handles a model and its nested models hold, in flows too.
    private fun ClassId.handledResources(
        session: FirSession,
        visited: MutableSet<ClassId>
    ): List<ClassId> {
        if (this in KotlinBuiltins || !visited.add(this)) {
            return emptyList()
        }

        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(this) as? FirClassSymbol<*>
        val parameters = symbol?.primaryConstructorIfAny(session)?.valueParameterSymbols.orEmpty()

        return parameters.flatMap { it.resolvedReturnType.handledResources(session, visited) }
    }

    private fun ConeKotlinType.handledResources(
        session: FirSession,
        visited: MutableSet<ClassId>
    ): List<ClassId> {
        val type = fullyExpandedType(session) as? ConeClassLikeType ?: return emptyList()
        val arguments = type.typeArguments.mapNotNull { it.type }

        if (type.classId == Shuttle.Resource.handle) {
            return arguments.mapNotNull { it.classId }
        }

        return type.classId.handledResources(session, visited) +
                arguments.flatMap { it.handledResources(session, visited) }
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

    // CompositePrimitive<Type, Mapper> in a twin field type, its type arguments included.
    private fun ConeKotlinType.composites(): List<Pair<ClassId, ClassId>> {
        val arguments = (this as? ConeClassLikeType)?.typeArguments.orEmpty()
            .mapNotNull { it.type }

        if (classId == Shuttle.Primitive.composite) {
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

    // The element types of the streams a model holds, its nested models included.
    // A model reached twice, through a cycle, holds nothing more.
    private fun ClassId.streams(
        session: FirSession,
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
                in Streams -> listOfNotNull(element)
                in KotlinBuiltins -> emptyList()
                else -> type.classId.streams(session, visited)
            }
        }
    }
}

private val TwinNames = listOf(
    Shuttle.Adapter.importName,
    Shuttle.Adapter.exportName,
    Shuttle.Adapter.transferName
)
