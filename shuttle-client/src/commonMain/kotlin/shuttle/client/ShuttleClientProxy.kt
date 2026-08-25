package shuttle.client

import shuttle.client.function.ExceptionHandler
import shuttle.client.function.FunctionContainer
import shuttle.client.function.FunctionFactory

public interface ShuttleClientProxy<Functions : FunctionContainer> {

    public fun registerFunctions(factory: FunctionFactory): Functions

    public fun createExceptionHandler(): ExceptionHandler<*>? = null
}