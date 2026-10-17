package shuttle.annotation

@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.BINARY)
public annotation class Service(
    val id: String,
    val functions: Array<Function> = [],
    val faults: Array<Fault> = []
)