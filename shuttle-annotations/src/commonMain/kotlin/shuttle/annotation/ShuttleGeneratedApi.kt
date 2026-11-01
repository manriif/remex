package shuttle.annotation

@RequiresOptIn(
    message = "This API is reserved for the code the Shuttle plugin generates.",
    level = RequiresOptIn.Level.ERROR
)
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
public annotation class ShuttleGeneratedApi
