package shuttle.client.compiler.block

internal interface ReturnInterceptor<R> {

    fun intercept(
        block: Block<R>,
        value: R
    )
}