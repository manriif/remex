package remex.compiler.fir.adapter

import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name

internal class TwinFunction(
    val name: Name,
    val receiver: ConeKotlinType?,
    val returnType: ConeKotlinType,
    val parameters: Map<Name, ConeKotlinType> = emptyMap(),
)

/**
 * How a model field maps to a twin field. Anything but Mapped is reported by AdapterChecker.
 */
internal sealed interface TwinField {

    data class Mapped(val type: ConeKotlinType) : TwinField

    data object Unsupported : TwinField

    /**
     * A stream in a twin that cannot hold one.
     */
    data object Stream : TwinField

    /**
     * A StateFlow or a SharedFlow, which no twin holds.
     */
    data object HotFlow : TwinField

    /**
     * A case of a sealed model, which travels only as a value of its sealed class.
     */
    data class Case(val model: ClassId) : TwinField

    /**
     * A model without one of the annotations its position allows.
     */
    data class Unannotated(val model: ClassId, val allowed: List<Twin>) : TwinField
}
