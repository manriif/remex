package remex.annotation

import kotlin.reflect.KClass

/**
 * Declares a value type that a service exposes, like a `Duration`, whose values cross the wire
 * through a mapper.
 *
 * Programs handle a composite like a builtin value. An enum is a composite without being
 * declared, so declare one only to map it differently.
 *
 * @property type the type of the values
 * @property mapper an object implementing `remex.adapter.Mapper` from [type] to a builtin or a
 * [FunctionInOut] model
 */
@Target
@Retention(BINARY)
public annotation class Composite(
    val type: KClass<*>,
    val mapper: KClass<*>
)
