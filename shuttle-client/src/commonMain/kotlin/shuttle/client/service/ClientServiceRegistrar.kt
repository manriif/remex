package shuttle.client.service

public interface ClientServiceRegistrar {

    public fun <Service> register(
        id: String,
        factory: ClientServiceFactory<Service>
    ): Service
}