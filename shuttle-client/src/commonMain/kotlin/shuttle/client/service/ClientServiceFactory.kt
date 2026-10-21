package shuttle.client.service

public interface ClientServiceFactory<Service> {

    public fun create(registrars: ClientServiceRegistrars): Service
}