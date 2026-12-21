package remex.annotation

/**
 * Marks a class as a model: a class of the application whose values cross between a client and
 * its server, as the values of the properties of its primary constructor.
 *
 * ```kotlin
 * @Model
 * class Note(val id: Long, val title: String)
 * ```
 *
 * Service functions and programs take and return models. A direct call passes an instance of the
 * class and receives one, like `client.rename(Note(1, "Ideas"))`. A program holds a model as its
 * `Reference`, whose fields are references with capitalized names, like `note.Title`, and builds
 * one from references, like `Note(id, title)`.
 *
 * A sealed interface or class is a model too, once each class below it is one. A program then
 * narrows a value to one of its cases with `Is`, `As` or `When`.
 *
 * ```kotlin
 * @Model
 * sealed interface Block {
 *
 *     @Model
 *     class Text(val text: String) : Block
 *
 *     @Model
 *     data object Divider : Block
 * }
 * ```
 *
 * The class is concrete, and the parameters of its constructor are all properties. A property
 * declared in the body does not cross.
 */
@Target(CLASS)
@Retention(BINARY)
public annotation class Model
