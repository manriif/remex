package shuttle.plugins.compiler.fir.adapter

import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.descriptors.Visibilities
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.FirDeclarationOrigin
import org.jetbrains.kotlin.fir.declarations.primaryConstructorIfAny
import org.jetbrains.kotlin.fir.extensions.ExperimentalTopLevelDeclarationsGenerationApi
import org.jetbrains.kotlin.fir.extensions.FirDeclarationGenerationExtension
import org.jetbrains.kotlin.fir.extensions.FirDeclarationPredicateRegistrar
import org.jetbrains.kotlin.fir.extensions.MemberGenerationContext
import org.jetbrains.kotlin.fir.extensions.NestedClassGenerationContext
import org.jetbrains.kotlin.fir.extensions.predicate.LookupPredicate
import org.jetbrains.kotlin.fir.extensions.predicateBasedProvider
import org.jetbrains.kotlin.fir.plugin.createCompanionObject
import org.jetbrains.kotlin.fir.plugin.createConstructor
import org.jetbrains.kotlin.fir.plugin.createDefaultPrivateConstructor
import org.jetbrains.kotlin.fir.plugin.createMemberProperty
import org.jetbrains.kotlin.fir.plugin.createNestedClass
import org.jetbrains.kotlin.fir.resolve.defaultType
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirConstructorSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirPropertySymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.SpecialNames
import org.jetbrains.kotlin.name.SpecialNames.DEFAULT_NAME_FOR_COMPANION_OBJECT
import shuttle.plugins.compiler.Shuttle

internal abstract class AbstractImportAdapterDeclarationExtension(
    session: FirSession,
    private val generatorKey: GeneratedDeclarationKey,
    private val predicate: LookupPredicate,
    private val adapterClassId: ClassId
) : FirDeclarationGenerationExtension(session) {

    private val annotatedClasses by lazy {
        session.predicateBasedProvider.getSymbolsByPredicate(predicate)
            .filterIsInstance<FirRegularClassSymbol>()
    }

    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        register(predicate)
    }

    @ExperimentalTopLevelDeclarationsGenerationApi
    override fun getTopLevelClassIds(): Set<ClassId> = annotatedClasses.map { it.classId }.toSet()

    override fun getNestedClassifiersNames(
        classSymbol: FirClassSymbol<*>,
        context: NestedClassGenerationContext
    ): Set<Name> {
        if (classSymbol !is FirRegularClassSymbol) {
            return emptySet()
        }

        if (!session.predicateBasedProvider.matches(predicate, classSymbol)) {
            return emptySet()
        }

        if (classSymbol.resolvedCompanionObjectSymbol != null) {
            return setOf(Shuttle.Adapter.importName)
        }

        return setOf(
            DEFAULT_NAME_FOR_COMPANION_OBJECT,
            Shuttle.Adapter.importName
        )
    }

    override fun getCallableNamesForClass(
        classSymbol: FirClassSymbol<*>,
        context: MemberGenerationContext
    ): Set<Name> {
        if (classSymbol !is FirRegularClassSymbol) {
            return emptySet()
        }

        val origin = classSymbol.origin as? FirDeclarationOrigin.Plugin ?: return emptySet()
        val classId = classSymbol.classId

        if (origin.key != generatorKey || !classId.isNestedClass) {
            return emptySet()
        }

        return when (classId.shortClassName) {
            DEFAULT_NAME_FOR_COMPANION_OBJECT -> setOf(SpecialNames.INIT)

            Shuttle.Adapter.importName -> buildSet {
                add(SpecialNames.INIT)

                classSymbol.getOuterClassValueParameters().forEach { symbol ->
                    add(symbol.name)
                }
            }

            else -> emptySet()
        }
    }

    override fun generateNestedClassLikeDeclaration(
        owner: FirClassSymbol<*>,
        name: Name,
        context: NestedClassGenerationContext,
    ): FirClassLikeSymbol<*>? {
        val classLike = when (name) {
            DEFAULT_NAME_FOR_COMPANION_OBJECT -> createCompanionObject(owner, generatorKey) {
                superType(
                    adapterClassId.constructClassLikeType(
                        arrayOf(
                            owner.defaultType(),
                            owner.defaultType()
                        )
                    )
                )
            }

            Shuttle.Adapter.importName -> createNestedClass(owner, name, generatorKey)
            else -> return null
        }

        return classLike.symbol
    }

    override fun generateConstructors(context: MemberGenerationContext): List<FirConstructorSymbol> {
        val constructor = when (context.owner.classId.shortClassName) {
            DEFAULT_NAME_FOR_COMPANION_OBJECT -> createDefaultPrivateConstructor(
                context.owner,
                generatorKey
            )

            Shuttle.Adapter.importName -> createConstructor(
                owner = context.owner,
                key = generatorKey,
                isPrimary = true,
                generateDelegatedNoArgConstructorCall = true
            ) {
                visibility = Visibilities.Internal

                context.owner.getOuterClassValueParameters().forEach { symbol ->
                    valueParameter(symbol.name, symbol.resolvedReturnType)
                }
            }

            else -> return emptyList()
        }

        return listOf(constructor.symbol)
    }

    /*override fun generateFunctions(
        callableId: CallableId,
        context: MemberGenerationContext?
    ): List<FirNamedFunctionSymbol> {
        val owner = context?.owner ?: return emptyList()
        val ownerKey = (owner.origin as? FirDeclarationOrigin.Plugin)?.key ?: return emptyList()
        if (ownerKey != generatorKey) return emptyList()
        if (callableId.callableName != Name.identifier("ezfef")) return emptyList()

        val function = createMemberFunction(
            owner,
            generatorKey,
            callableId.callableName,
            session.builtinTypes.intType.coneType
        ) {
            withGeneratedDefaultBody()
        }

        return listOf(function.symbol)
    }*/

    override fun generateProperties(
        callableId: CallableId,
        context: MemberGenerationContext?
    ): List<FirPropertySymbol> {
        if (context == null) {
            return emptyList()
        }

        val origin = context.owner.origin as? FirDeclarationOrigin.Plugin ?: return emptyList()
        val classId = context.owner.classId

        if (origin.key != generatorKey || !classId.isNestedClass) {
            return emptyList()
        }

        val parameter = context.owner.primaryConstructorIfAny(session)
            ?.valueParameterSymbols
            ?.firstOrNull { it.name == callableId.callableName }
            ?: return emptyList()

        val property = createMemberProperty(
            context.owner,
            generatorKey,
            parameter.name,
            parameter.resolvedReturnType
        )

        return listOf(property.symbol)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun FirClassSymbol<*>.getOuterClassValueParameters() = classId.outerClassId
        ?.let { session.symbolProvider.getClassLikeSymbolByClassId(it) as? FirRegularClassSymbol }
        ?.primaryConstructorIfAny(session)?.valueParameterSymbols
        .orEmpty()
}