package shuttle.client.service

import shuttle.annotation.ClientService
import shuttle.service.CoreService
import shuttle.service.IntService

@ClientService(CoreService::class)
public interface CoreClientService

@ClientService(IntService::class)
public interface IntClientService