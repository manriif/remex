package shuttle.client.function

public interface FunctionContainer {

    public val name: String
        get() = this::class.simpleName ?: "<Unknown>"
}