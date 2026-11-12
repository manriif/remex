package shuttle.annotation

@RequiresOptIn(
    message = "This API is reserved for the code the Shuttle plugin generates.",
    level = ERROR
)
@Retention(BINARY)
@Target(CLASS, FUNCTION, PROPERTY)
public annotation class ShuttleGeneratedApi
