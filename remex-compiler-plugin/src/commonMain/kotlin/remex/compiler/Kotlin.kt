package remex.compiler

import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds

internal val KotlinBuiltins = listOf(
    StandardClassIds.Boolean,
    StandardClassIds.Byte,
    StandardClassIds.Short,
    StandardClassIds.Int,
    StandardClassIds.Long,
    StandardClassIds.Float,
    StandardClassIds.Double,
    StandardClassIds.Char,
    StandardClassIds.String,
    StandardClassIds.primitiveArrayTypeByElementType.getValue(StandardClassIds.Byte),
)

/**
 * The primitive arrays but ByteArray, a builtin, each with the builtin of its elements. Each is
 * an array of references, like Array<Int>.
 */
internal val KotlinPrimitiveArrays: Map<ClassId, ClassId> = listOf(
    StandardClassIds.Boolean,
    StandardClassIds.Short,
    StandardClassIds.Int,
    StandardClassIds.Long,
    StandardClassIds.Float,
    StandardClassIds.Double,
    StandardClassIds.Char
).associateBy { StandardClassIds.primitiveArrayTypeByElementType.getValue(it) }

/**
 * An existing model keeps its collections. Each travels whole, as the list of its elements.
 */
internal val KotlinCollections = setOf(
    StandardClassIds.List,
    StandardClassIds.Set,
    StandardClassIds.Array
) + KotlinPrimitiveArrays.keys

/**
 * Kotlin's Pair and Triple, which travel as the leaves of their parts, like a model.
 */
internal val KotlinPair = ClassId(StandardClassIds.BASE_KOTLIN_PACKAGE, Name.identifier("Pair"))

internal val KotlinTriple =
    ClassId(StandardClassIds.BASE_KOTLIN_PACKAGE, Name.identifier("Triple"))

/**
 * What closes on the server: Kotlin's AutoCloseable, which is an alias of Java's on the JVM,
 * where a supertype shows as the class it expands to, and the suspending one of Remex.
 */
internal val Closeables = setOf(
    ClassId(StandardClassIds.BASE_KOTLIN_PACKAGE, Name.identifier("AutoCloseable")),
    ClassId(FqName("java.lang"), Name.identifier("AutoCloseable")),
    Remex.Server.suspendCloseable
)

internal val KotlinTuples = mapOf(
    KotlinPair to Remex.Reference.pair,
    KotlinTriple to Remex.Reference.triple
)
