package shuttle.client.environment

import shuttle.annotation.Client
import shuttle.service.CoreService
import shuttle.service.IntService
import shuttle.service.StringService
import shuttle.client.function.FunctionFactory

@Client(CoreService::class, IntService::class, StringService::class)
public interface ClientEnvironment {

    ///////////////////////////////////////////////////////////////////////////
    // Factory
    ///////////////////////////////////////////////////////////////////////////

    public interface Factory<Environment : ClientEnvironment> {

        public fun create(factory: FunctionFactory): Environment
    }
}