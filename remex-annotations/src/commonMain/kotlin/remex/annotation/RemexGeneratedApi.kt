package remex.annotation

@RequiresOptIn(
    message = "This API is reserved for Remex and the code its plugin generates.",
    level = ERROR
)
@Retention(BINARY)
@Target(CLASS, FUNCTION, PROPERTY)
public annotation class RemexGeneratedApi
