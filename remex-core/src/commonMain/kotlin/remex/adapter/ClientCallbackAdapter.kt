package remex.adapter

import remex.annotation.RemexGeneratedApi

// How the client answers the server calling one of its callbacks back: the adapters its values are
// read with, like the elements of a collector, the adapter its result is written with, like the
// elements of a flow, null for Unit, and the call of the callback with the values read.
@RemexGeneratedApi
public class ClientCallbackAdapter<F : Function<*>>(
    public val values: List<ExportAdapter<*, *>>,
    public val result: ImportAdapter<*, *>?,
    public val call: suspend (callback: F, values: List<Any?>) -> Any?
)
