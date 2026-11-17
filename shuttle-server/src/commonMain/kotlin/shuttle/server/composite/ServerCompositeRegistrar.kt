package shuttle.server.composite

import shuttle.annotation.ShuttleGeneratedApi
import shuttle.server.adapter.ResourceArgumentReader

// The composites a service declares, by the key of their type, mapper and transfer. A program
// reads the text of one like Kotlin's toString, and orders one of a comparable type like Kotlin's
// compareTo: its value, read back from its transfer.
@ShuttleGeneratedApi
public interface ServerCompositeRegistrar {

    public fun create(
        key: Long,
        text: (transfer: ResourceArgumentReader) -> String,
        order: CompositeOrder<*>?
    )
}
