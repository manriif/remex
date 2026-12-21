package remex.handle

import remex.annotation.RemexGeneratedApi

/**
 * An object that the server owns, typed by the handle marker that its service declares.
 *
 * Programs hold it, but it never leaves the server, and Remex never closes it. A model that a
 * function takes or returns holds one in a field, to pass the object from a function to another:
 *
 * ```kotlin
 * @Model
 * class Lookup(val library: ServerHandle<Library>, val name: String)
 * ```
 *
 * Only Remex creates handles.
 *
 * @param T the handle marker
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface ServerHandle<out T>
