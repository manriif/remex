package remex.annotation

/**
 * Marks a model that programs return or emit, directly or inside another model.
 *
 * The program builds it from references, and the client receives an instance of the class. It
 * may hold flows, which the client collects, but no flow collector. A model that programs also
 * take is a [ProgramInOut] one.
 */
@Target(CLASS)
@Retention(BINARY)
public annotation class ProgramOutput
