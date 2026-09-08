package shuttle.server.exception

public fun interface ThrowableIdentifier {

    public fun identify(throwable: Throwable): Boolean
}