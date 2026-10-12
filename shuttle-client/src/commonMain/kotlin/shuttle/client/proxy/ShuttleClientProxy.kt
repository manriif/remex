package shuttle.client.proxy

import shuttle.client.function.FunctionFactory

public interface ShuttleClientProxy<Api : ProxyApi> {

    public fun createApi(factory: FunctionFactory): Api

    public fun createExceptionHandler(): ExceptionHandler<*>? = null
}