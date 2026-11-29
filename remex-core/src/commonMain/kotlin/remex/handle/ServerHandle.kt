package remex.handle

import remex.annotation.RemexGeneratedApi

/**
 * An object that the server owns, typed by the handle marker that its service declares.
 *
 * Programs hold it, but it never leaves the server, and Remex never closes it. Only Remex creates
 * handles.
 *
 * @param T the handle marker
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface ServerHandle<out T>
