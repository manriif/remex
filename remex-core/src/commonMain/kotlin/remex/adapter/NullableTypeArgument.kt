package remex.adapter

import remex.annotation.RemexGeneratedApi

// What a field typed by a nullable type parameter, like next: T?, gives the scope of its twin as
// adapter, since the twin knows no adapter of its type arguments. The field travels behind its
// own presence, whatever the argument.
@RemexGeneratedApi
public object NullableTypeArgument
