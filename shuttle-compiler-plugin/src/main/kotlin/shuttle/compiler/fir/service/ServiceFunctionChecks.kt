package shuttle.compiler.fir.service

import org.jetbrains.kotlin.KtSourceElement
import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.declarations.primaryConstructorIfAny
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.isMarkedNullable
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.compiler.Kotlinx
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.HeldType
import shuttle.compiler.fir.ShuttleErrors
import shuttle.compiler.fir.adapter.FunctionOutputTwin
import shuttle.compiler.fir.adapter.FunctionInputTwin
import shuttle.compiler.fir.adapter.KotlinBuiltins
import shuttle.compiler.fir.adapter.Twin
import shuttle.compiler.fir.adapter.KotlinCollections
import shuttle.compiler.fir.adapter.TwinField

// An operator extension follows the Kotlin operator of its name.
internal object OperatorCheck : ServiceCheck {

    private val UnaryOperators = setOf("unaryPlus", "unaryMinus", "not", "inc", "dec")

    private val BinaryOperators = setOf(
        "plus", "minus", "times", "div", "rem", "compareTo", "contains", "rangeTo", "rangeUntil"
    )

    private val Operators = UnaryOperators + BinaryOperators + "get" + "set" + "invoke"

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(service: CheckedService) {
        service.description.functions.filter { it.operator }.forEach { function ->
            val name = function.name.asString()
            val arguments = function.arguments(service.session)

            val problem = when {
                function.kind != Extension -> "must be an extension"
                name !in Operators -> "is not one of ${Operators.joinToString()}"
                name in UnaryOperators && arguments != 0 -> "takes its receiver only"
                name in BinaryOperators && arguments != 1 -> "takes its receiver and one argument"
                name == "get" && arguments < 1 -> "takes its receiver and at least one argument"

                // Programs increment references, which have no subtypes.
                (name == "inc" || name == "dec") && function.output != function.input ->
                    "must return the type of its receiver"

                name == "compareTo" && function.output.builtin != StandardClassIds.Int ->
                    "must return Int"

                name == "contains" && function.output.builtin != StandardClassIds.Boolean ->
                    "must return Boolean"

                else -> null
            }

            if (problem != null) {
                reporter.reportOn(
                    service.sourceOf(function.source, function.marker),
                    ShuttleErrors.INVALID_OPERATOR,
                    function.displayName,
                    problem
                )
            }
        }
    }

    // The arguments an extension takes after its receiver, the first field of its input model.
    private fun ServiceFunction.arguments(session: FirSession): Int = when (input) {
        is ServiceType.Model -> (inputFields(session).size - 1).coerceAtLeast(0)
        else -> 0
    }

    private val ServiceType.builtin: ClassId?
        get() = (this as? ServiceType.Builtin)?.value
}

// A flow function returns its flow, which runs when collected, so it does not suspend, like in
// Kotlin. Its elements cross like the outputs of functions. An absent flow is an empty one, and
// Shuttle flows are cold, so a hot one is never declared.
internal object FlowCheck : ServiceCheck {

    private val Hot = Kotlinx.Coroutines.Flow.hot.toList()

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(service: CheckedService) {
        val session = service.session

        // The description takes the elements through a collector, its input ends with it.
        service.description.functions.filter { it.flow }.forEach { function ->
            val collector = function.inputFields(session).lastOrNull()?.takeIf { field ->
                !field.isMarkedNullable && field.classId == Kotlinx.Coroutines.Flow.flowCollector
            }

            val element = collector?.typeArguments?.singleOrNull()?.type
                ?.fullyExpandedType() as? ConeClassLikeType

            val emitted = element != null &&
                    FunctionOutputTwin.element(element, session) is TwinField.Mapped

            val problem = when {
                function.kind != Regular && function.kind != Extension -> "must be a function"
                function.operator -> "cannot be an operator"
                !emitted -> "must emit a type a function can return"
                else -> null
            }

            if (problem != null) {
                report(service, function.source, function.marker, function.displayName, problem)
            }
        }

        val declared = service.declaration.symbol.signatureFunctions(session, markers = emptyList())

        declared.forEach { function ->
            val output = function.output

            val problem = when {
                output.classId == Kotlinx.Coroutines.Flow.flow && output.nullable ->
                    "cannot return a nullable Flow, an empty one stands for no element"

                function.flow && function.suspend ->
                    "must not suspend, its flow runs when it is collected"

                else -> null
            }

            if (problem != null) {
                report(service, function.source, marker = null, function.displayName, problem)
            }

            val types = listOfNotNull(function.receiver, output) + function.parameters.map {
                it.second
            }

            if (types.any { it.holdsMarker(Hot) }) {
                reporter.reportOn(service.sourceOf(function.source), ShuttleErrors.HOT_FLOW)
            }
        }
    }

    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun report(
        service: CheckedService,
        source: KtSourceElement?,
        marker: ClassId?,
        name: String,
        problem: String
    ) {
        val written = service.sourceOf(source, marker)
        reporter.reportOn(written, ShuttleErrors.INVALID_FLOW, name, problem)
    }
}

// A lambda is a trailing parameter of a function, like a Kotlin trailing lambda. The server calls
// it while the function runs, so it takes values the function could return, at most 22, and gives
// a result the function could take. Its receiver is a marker, which programs get as a context.
// Only programs pass lambdas.
internal object LambdaCheck : ServiceCheck {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(service: CheckedService) {
        val description = service.description
        val markers = description.resources + description.handles

        fun crosses(type: SignatureType) = FunctionOutputTwin.field(
            type.wire(description.resources, description.handles),
            service.session
        ) is TwinField.Mapped

        description.functions.forEach { function ->
            val signature = function.signature
            val lambdas = signature.lambdas.map { it.second }
            val values = lambdas.flatMap { it.arguments.dropLast(1) }
            val results = lambdas.map { it.arguments.last() }

            // A callback of the client is a value, which the next check sees to.
            val passed = signature.values.filter { (name, _) -> name !in signature.callbacks }

            val problem = when {
                passed.any { it.second.holdsLambda } ->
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

                results.any { !it.isLambdaResult(description) } ->
                    "takes a lambda whose result is a resource, nullable or generic"

                else -> null
            }

            if (problem != null) {
                reporter.reportOn(
                    service.sourceOf(function.source, function.marker),
                    ShuttleErrors.UNSUPPORTED_LAMBDA,
                    function.displayName,
                    problem
                )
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
}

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

// An inline function takes and returns types with a reference in programs.
internal object InlineCheck : ServiceCheck {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(service: CheckedService) {
        service.description.inlines.filter { !it.supported }.forEach { inline ->
            reporter.reportOn(
                service.sourceOf(inline.source),
                ShuttleErrors.UNSUPPORTED_INLINE_TYPE,
                inline.name.asString()
            )
        }
    }
}

// What the inputs and outputs of the functions hold, at any depth. A stream of an input is
// collected or emitted to, which suspends, and a collection comes whole, so its elements hold no
// stream. The composites, resources and handles a function holds are declared by the service or
// by its dependencies.
internal object HeldTypeCheck : ServiceCheck {

    private val Collected = KotlinCollections + StandardClassIds.Map

    private val TwinNames = listOf(
        Shuttle.Adapter.importName,
        Shuttle.Adapter.exportName,
        Shuttle.Adapter.transferName
    )

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(service: CheckedService) {
        val session = service.session
        val description = service.description

        description.functions.forEach { function ->
            val input = function.inputTypes(session)
            val held = input + function.outputTypes(session)
            val source = service.sourceOf(function.source, function.marker)
            val name = function.displayName

            val streams = input.filter { it.classId in Kotlinx.Coroutines.Flow.streams }
            val nested = streams.any { stream -> stream.holders.any { it in Collected } }
            val direct = streams.any { stream -> stream.holders.none { it in Collected } }

            if (direct && !function.suspend) {
                reporter.reportOn(source, ShuttleErrors.STREAM_INPUT_NOT_SUSPEND, name)
            }

            if (nested) {
                reporter.reportOn(source, ShuttleErrors.NESTED_STREAM_INPUT, name)
            }

            undeclaredComposites(held, description.composites, session).forEach { (type, mapper) ->
                reporter.reportOn(source, ShuttleErrors.UNDECLARED_COMPOSITE, name, type, mapper)
            }

            held.markers(Shuttle.Resource.handle).filter { it !in description.resources }
                .forEach { reporter.reportOn(source, ShuttleErrors.UNDECLARED_RESOURCE, name, it) }

            held.markers(Shuttle.Handle.serverHandle).filter { it !in description.handles }
                .forEach { reporter.reportOn(source, ShuttleErrors.UNDECLARED_HANDLE, name, it) }

            // An enum crosses as a composite, alone or as a field.
            val alone = listOf(function.input, function.output)
                .filterIsInstance<ServiceType.Composite>()
                .map { it.type }

            (held.map { it.classId } + alone).distinct().filter(session::isEnumWithoutEntries)
                .forEach { reporter.reportOn(source, ShuttleErrors.ENUM_WITHOUT_ENTRIES, name, it) }
        }
    }

    // The twins of a model carry the mapper of each composite field, found in their module.
    // The server maps a composite only with the service's own composites and its dependencies'.
    // An enum or a sealed hierarchy of objects no composite maps needs no declaration, nor does a
    // subtype of a declared composite.
    private fun undeclaredComposites(
        held: List<HeldType>,
        composites: Map<ClassId, ClassId>,
        session: FirSession
    ): List<Pair<ClassId, ClassId>> {
        val mapped = held.flatMap { it.classId.twinComposites(session) }.distinct()

        return mapped.filter { (type, mapper) ->
            val declared = composites[type] ?: session.ancestorMapper(type, composites)
            !mapper.isAutomaticMapper && declared != mapper
        }
    }

    // The composites the twin of a model maps, with their mapper. A class without a twin, like a
    // builtin or a composite, maps nothing.
    private fun ClassId.twinComposites(session: FirSession): List<Pair<ClassId, ClassId>> {
        val twin = TwinNames.firstNotNullOfOrNull { name ->
            session.symbolProvider.getClassLikeSymbolByClassId(createNestedClassId(name))
                as? FirClassSymbol<*>
        } ?: return emptyList()

        return twin.primaryConstructorIfAny(session)?.valueParameterSymbols.orEmpty()
            .flatMap { it.resolvedReturnType.composites() }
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

    // The markers of the handles of a kind, like Connection for ResourceHandle<Connection>.
    private fun List<HeldType>.markers(handle: ClassId): List<ClassId> =
        filter { it.classId == handle }
            .flatMap { held -> held.type.typeArguments.mapNotNull { it.type?.classId } }
            .distinct()
}

///////////////////////////////////////////////////////////////////////////
// Inputs
///////////////////////////////////////////////////////////////////////////

// The field types of a model input, in order. A synthesized model is read from the signature,
// since it is written in the client module.
private fun ServiceFunction.inputFields(session: FirSession): List<ConeClassLikeType> =
    models?.input?.fields?.map { it.second } ?: input.fieldTypes(session)

private fun ServiceType.fieldTypes(session: FirSession): List<ConeClassLikeType> {
    val model = (this as? ServiceType.Model)?.model ?: return emptyList()
    val symbol = session.symbolProvider.getClassLikeSymbolByClassId(model) as? FirClassSymbol<*>

    return symbol?.primaryConstructorIfAny(session)?.valueParameterSymbols.orEmpty()
        .mapNotNull { it.resolvedReturnType.fullyExpandedType(session) as? ConeClassLikeType }
}
