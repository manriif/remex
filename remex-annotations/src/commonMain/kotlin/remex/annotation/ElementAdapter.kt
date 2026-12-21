package remex.annotation

/**
 * Marks a parameter of the program DSL that takes the adapter of the elements of a collection, or
 * of the keys or the values of a map.
 *
 * The compiler plugin reports the adapter of a flow or of a flow collector there. A collection
 * crosses whole with its elements, while a flow and a flow collector cross apart.
 */
@RemexGeneratedApi
@Target(VALUE_PARAMETER)
@Retention(BINARY)
public annotation class ElementAdapter
