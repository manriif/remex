package remex.client.composite

import remex.adapter.Mapper
import remex.annotation.RemexGeneratedApi

// The composites a service declares, by the key of their type, mapper and transfer. A program
// reading the text of one asks the server, which reads its value back from its transfer.
@RemexGeneratedApi
public interface ClientCompositeRegistrar {

    public fun create(key: Long, mapper: Mapper<*, *>)
}
