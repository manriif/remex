package shuttle.client.proxy

public interface ProxyApi {

    public val name: String
        get() = this::class.simpleName ?: "<Unknown>"
}