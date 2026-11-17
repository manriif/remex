package shuttle.adapter

import shuttle.annotation.ShuttleGeneratedApi

// What a field typed by a nullable type parameter, like next: T?, gives the scope of its twin as
// adapter, since the twin knows no adapter of its type arguments. The field travels behind its
// own presence, whatever the argument.
@ShuttleGeneratedApi
public object NullableTypeArgument
