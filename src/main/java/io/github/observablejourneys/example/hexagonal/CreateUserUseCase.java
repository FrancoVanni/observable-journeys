package io.github.observablejourneys.example.hexagonal;

import io.github.observablejourneys.LogHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Example use case (input port) that creates a user in the hexagonal example.
 *
 * <p>This is a conceptual example showing how a use case instruments its flow:
 * <ul>
 *   <li>{@code STEP} for meaningful stages (validation, persistence);</li>
 *   <li>{@code WARN} for an expected functional case (e.g. duplicate);</li>
 *   <li>{@code FAIL} for an unexpected technical error;</li>
 *   <li>{@code CALL} / {@code CALL_RESPONSE} delegated to the adapter.</li>
 * </ul>
 *
 * <p>Entry/exit are typically emitted at the entrypoint that drives this use
 * case (see the MVC example), so they are omitted here.
 */
public class CreateUserUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(CreateUserUseCase.class);

    private final UserRepository userRepository;
    private final ExternalProviderAdapter externalProvider;

    public CreateUserUseCase(UserRepository userRepository, ExternalProviderAdapter externalProvider) {
        this.userRepository = userRepository;
        this.externalProvider = externalProvider;
    }

    /**
     * Creates a user and notifies an external dependency.
     *
     * @param name   neutral example user name
     * @param flowId correlation id for the whole flow
     * @return the technical identifier assigned to the new user, or {@code null}
     *         when the user already exists (an expected functional case)
     */
    public String createUser(String name, String flowId) {
        LogHelper.step(LOG, "validate_input")
                .flowId(flowId)
                .status("ok")
                .emit();

        if (userRepository.exists(name)) {
            // Expected functional case: not an error, but worth recording.
            LogHelper.warn(LOG, this, "create_user")
                    .flowId(flowId)
                    .status("ALREADY_EXISTS")
                    .emit();
            return null;
        }

        try {
            String userId = userRepository.save(name);

            LogHelper.step(LOG, "persist_user")
                    .flowId(flowId)
                    .status("ok")
                    .field("userId", userId)
                    .emit();

            externalProvider.notifyUserCreated(userId, flowId);
            return userId;
        } catch (RuntimeException e) {
            LogHelper.fail(LOG, this, "persist_user")
                    .flowId(flowId)
                    .errorCode("ERR_INTERNAL")
                    .cause(e)
                    .emit();
            throw e;
        }
    }
}
