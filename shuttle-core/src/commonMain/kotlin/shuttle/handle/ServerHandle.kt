package shuttle.handle

import shuttle.annotation.ShuttleGeneratedApi

// An object the server owns, typed by the marker its service declares. Programs hold it, but it
// never leaves the server, and Shuttle never closes it. Only Shuttle creates handles.
@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface ServerHandle<out T>
