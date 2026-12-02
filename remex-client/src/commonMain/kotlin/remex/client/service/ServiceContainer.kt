package remex.client.service

/**
 * Holds the services of a client environment.
 *
 * The compiler plugin generates the direct calls of each service as extensions of it, like
 * `client.search("kotlin")`, so a [remex.client.RemexClient] offers them.
 *
 * @param Services the services of the environment
 */
public interface ServiceContainer<Services> {

    /**
     * The services of the environment, which the generated direct calls use.
     */
    public val services: Services
}
