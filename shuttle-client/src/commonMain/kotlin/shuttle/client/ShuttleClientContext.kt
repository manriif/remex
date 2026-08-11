package shuttle.client

import shuttle.client.invocable.ExceptionHandler
import shuttle.client.function.FunctionFactory

public interface ShuttleClientContext<Functions> {

    public fun registerFunctions(factory: FunctionFactory): Functions

    public fun createExceptionHandler(): ExceptionHandler<*, *>? = null
}