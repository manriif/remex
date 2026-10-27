package shuttle.server.service

public interface ServerServiceFactory<Service> {

    public fun create(service: Service): ServerService
}
