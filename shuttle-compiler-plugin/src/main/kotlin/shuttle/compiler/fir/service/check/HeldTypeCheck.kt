package shuttle.compiler.fir.service.check

import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.declarations.primaryConstructorIfAny
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.compiler.KotlinCollections
import shuttle.compiler.Kotlinx
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.HeldType
import shuttle.compiler.fir.ShuttleErrors
import shuttle.compiler.fir.service.ServiceType
import shuttle.compiler.fir.service.ancestorMapper
import shuttle.compiler.fir.service.isAutomaticMapper
import shuttle.compiler.fir.service.isEnumWithoutEntries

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
