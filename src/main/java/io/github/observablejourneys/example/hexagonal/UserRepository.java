package io.github.observablejourneys.example.hexagonal;

/**
 * Output port for persisting users in the hexagonal example.
 *
 * <p>Kept intentionally simple and generic: it carries no framework
 * annotations and no real persistence concerns.
 */
public interface UserRepository {

    /**
     * Returns whether a user with the given name already exists.
     *
     * @param name neutral example user name
     * @return {@code true} if the user already exists
     */
    boolean exists(String name);

    /**
     * Persists a user identified by the given name.
     *
     * @param name neutral example user name
     * @return a technical identifier for the stored user
     */
    String save(String name);
}
