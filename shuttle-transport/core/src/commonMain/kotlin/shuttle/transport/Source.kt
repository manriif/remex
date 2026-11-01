package shuttle.transport

// The values of one received message.
public interface Source : Reader {

    public fun exhausted(): Boolean
}
