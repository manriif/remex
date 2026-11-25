package remex.handle

import remex.annotation.RemexGeneratedApi

// An object the server owns, typed by the marker its service declares. Programs hold it, but it
// never leaves the server, and Remex never closes it. Only Remex creates handles.
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface ServerHandle<out T>
