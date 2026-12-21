package remex.annotation

import kotlin.reflect.KClass

/**
 * Declares a value type that a service uses without it being a [Model], like a class of a
 * library, with the mapper that makes its values cross. A service lists it in
 * [Service.composites].
 *
 * ```kotlin
 * object ColorMapper : Mapper<Color, Int> {
 *
 *     override fun map(value: Color): Int = value.rgb
 *
 *     override fun unmap(transfer: Int): Color = Color(transfer)
 * }
 *
 * @Service(id = "app.Notes", composites = [Composite(Color::class, ColorMapper::class)])
 * interface NotesService {
 *
 *     fun colorOf(id: Long): Color
 * }
 * ```
 *
 * Programs handle a composite like a builtin value, and turn a Kotlin value into one with
 * `Literal(value)`. An enum crosses as the position of its entry without being declared, so
 * declare one only to map it differently.
 *
 * @property type the type of the values
 * @property mapper an object implementing `remex.adapter.Mapper` from [type] to a builtin or a
 * [Model] of plain data
 */
@Target
@Retention(BINARY)
public annotation class Composite(
    val type: KClass<*>,
    val mapper: KClass<*>
)
