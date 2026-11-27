package remex.annotation

/**
 * Holds the KDoc of a service declaration, which compilation drops otherwise.
 *
 * The compiler plugin adds it to the compiled service, and the client API that another module
 * generates prints it back.
 *
 * @property text the text of the KDoc, without its delimiters and leading stars
 */
@RemexGeneratedApi
@Target(FUNCTION)
@Retention(BINARY)
public annotation class KDoc(val text: String)
