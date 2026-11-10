package shuttle.compiler.fir.service

import org.jetbrains.kotlin.fir.declarations.FirFile
import org.jetbrains.kotlin.fir.declarations.DirectDeclarationsAccess
import org.jetbrains.kotlin.fir.declarations.FirNamedFunction
import org.jetbrains.kotlin.fir.symbols.SymbolInternals
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.FirResolvedTypeRef
import org.jetbrains.kotlin.fir.types.FirTypeProjectionWithVariance
import org.jetbrains.kotlin.fir.types.FirTypeRef
import org.jetbrains.kotlin.fir.types.FirUserTypeRef
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.fir.types.isMarkedNullable
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import shuttle.compiler.fir.declaringFile
import shuttle.compiler.fir.resolveIn

// A function a service declares in its body, read as written. In the IDE, the service may not be
// resolved yet when declarations are generated, so its types are resolved here through the
// imports of its file, like class literals.
internal class SignatureFunction(
    val name: Name,
    val receiver: SignatureType?,
    val parameters: List<Pair<Name, SignatureType>>,
    val output: SignatureType?,
    val suspend: Boolean
)

// A type with its nullability and its type arguments.
internal class SignatureType(
    val classId: ClassId,
    val nullable: Boolean,
    val arguments: List<SignatureType>
) {

    // The Kotlin type, each class replaced by the one the map binds it to, like a marker by its
    // concrete type on the server.
    fun cone(bindings: Map<ClassId, ClassId> = emptyMap()): ConeClassLikeType =
        (bindings[classId] ?: classId).constructClassLikeType(
            arguments.map { it.cone(bindings) }.toTypedArray(),
            nullable
        )
}

// The abstract functions of the service body, those whose types can be read. Only raw parts are
// read, so the IDE never has to resolve the service first.
@OptIn(SymbolInternals::class, DirectDeclarationsAccess::class)
internal fun FirClassLikeSymbol<*>.signatureFunctions(): List<SignatureFunction> {
    val service = (this as? FirRegularClassSymbol)?.fir ?: return emptyList()
    val file = declaringFile()

    return service.declarations.filterIsInstance<FirNamedFunction>().mapNotNull { function ->
        val parameters = function.valueParameters.map { parameter ->
            parameter.name to (parameter.returnTypeRef.signatureType(file) ?: return@mapNotNull null)
        }

        SignatureFunction(
            name = function.name,
            receiver = function.receiverParameter?.typeRef?.let {
                it.signatureType(file) ?: return@mapNotNull null
            },
            parameters = parameters,
            output = function.returnTypeRef.signatureType(file),
            suspend = function.status.isSuspend
        )
    }
}

// A type from a library is resolved already, a type from source is read from its file.
private fun FirTypeRef.signatureType(file: FirFile?): SignatureType? = when (this) {
    is FirResolvedTypeRef -> coneType.signatureType()
    is FirUserTypeRef -> userType(file)
    else -> null
}

private fun FirUserTypeRef.userType(file: FirFile?): SignatureType? {
    val names = qualifier.map { it.name }
    val classId = file?.let { names.resolveIn(it, it.moduleData.session) } ?: return null

    val arguments = qualifier.last().typeArgumentList.typeArguments.map { argument ->
        val typeRef = (argument as? FirTypeProjectionWithVariance)?.typeRef ?: return null
        typeRef.signatureType(file) ?: return null
    }

    return SignatureType(classId, isMarkedNullable, arguments)
}

private fun ConeKotlinType.signatureType(): SignatureType? {
    val type = this as? ConeClassLikeType ?: return null
    val arguments = type.typeArguments.map { it.type?.signatureType() ?: return null }

    return SignatureType(type.lookupTag.classId, type.isMarkedNullable, arguments)
}
