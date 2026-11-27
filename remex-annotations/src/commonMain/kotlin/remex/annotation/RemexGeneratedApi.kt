package remex.annotation

/**
 * Marks an API reserved for Remex and the code that its compiler plugin generates. Other code
 * cannot use it.
 */
@RequiresOptIn(
    message = "This API is reserved for Remex and the code its plugin generates.",
    level = ERROR
)
@Retention(BINARY)
@Target(CLASS, CONSTRUCTOR, FUNCTION, PROPERTY)
public annotation class RemexGeneratedApi
