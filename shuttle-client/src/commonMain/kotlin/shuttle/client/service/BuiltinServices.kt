package shuttle.client.service

import shuttle.annotation.ClientService
import shuttle.service.CoreService

// All the body is generated
@ClientService(CoreService::class)
public interface CoreClientService {

    public suspend fun self(value: Int): Int
}