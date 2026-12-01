package remex.client.service

/**
 * Holds the services of a client environment.
 *
 * @param Services the services
 */
public interface ServiceContainer<Services> {

    /**
     * The services of the environment, which their programs and calls use.
     */
    public val services: Services
}