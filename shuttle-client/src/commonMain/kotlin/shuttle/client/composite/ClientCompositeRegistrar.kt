package shuttle.client.composite

import shuttle.adapter.Mapper
import shuttle.annotation.ShuttleGeneratedApi

// The composites a service declares, by the key of their type, mapper and transfer. A program
// reading the text of one asks the server, which reads its value back from its transfer.
@ShuttleGeneratedApi
public interface ClientCompositeRegistrar {

    public fun create(key: Long, mapper: Mapper<*, *>)
}
