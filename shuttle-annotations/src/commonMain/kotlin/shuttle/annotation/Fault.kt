package shuttle.annotation

// A fault model. Its parent is its superclass, which is a fault too.
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.BINARY)
public annotation class Fault
