package shuttle.annotation

@RequiresOptIn(
    message = "This API is reserved for the code the Shuttle plugin generates.",
    level = ERROR
)
@Retention(BINARY)
@Target(CLASS, FUNCTION)
public annotation class ShuttleGeneratedApi
