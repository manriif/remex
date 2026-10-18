package shuttle.plugins.compiler.fir.adapter

import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.extensions.predicate.LookupPredicate
import shuttle.plugins.compiler.Shuttle

internal class ImportAdapterGenerationExtension(session: FirSession) :
    AbstractImportAdapterGenerationExtension(session, predicate, Companion) {

    /*@ExperimentalTopLevelDeclarationsGenerationApi
    override fun generateTopLevelClassLikeDeclaration(classId: ClassId): FirClassLikeSymbol<*>? {
        if (classId != MY_CLASS_ID) return null
        val klass = createTopLevelClass(MY_CLASS_ID, Key)
        return klass.symbol
    }

    override fun generateConstructors(context: MemberGenerationContext): List<FirConstructorSymbol> {
        val classId = context.owner.classId
        require(classId == MY_CLASS_ID)
        val constructor =
            createConstructor(context.owner, Key /*generateDelegatedNoArgConstructorCall = true*/)
        return listOf(constructor.symbol)
    }

    override fun generateFunctions(
        callableId: CallableId,
        context: MemberGenerationContext?
    ): List<FirNamedFunctionSymbol> {
        val owner = context?.owner ?: return emptyList()
        val function = createMemberFunction(
            owner,
            Key,
            callableId.callableName,
            returnType = session.builtinTypes.stringType.coneType
        )
        return listOf(function.symbol)
    }

    override fun getCallableNamesForClass(
        classSymbol: FirClassSymbol<*>,
        context: MemberGenerationContext
    ): Set<Name> {
        return if (classSymbol.classId == MY_CLASS_ID) {
            setOf(FOO_ID.callableName, SpecialNames.INIT)
        } else {
            emptySet()
        }
    }

    @ExperimentalTopLevelDeclarationsGenerationApi
    override fun getTopLevelClassIds(): Set<ClassId> {
        return setOf(MY_CLASS_ID)
    }

    override fun hasPackage(packageFqName: FqName): Boolean {
        return packageFqName == MY_CLASS_ID.packageFqName
    }*/

    companion object : GeneratedDeclarationKey() {

        private val predicate = LookupPredicate.create {
            annotated(Shuttle.Annotation.input.asSingleFqName())
        }
    }
}