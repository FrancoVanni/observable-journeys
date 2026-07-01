package io.github.observablejourneys.example.hexagonal;

import io.github.observablejourneys.LogHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Example adapter that represents a call to a generic external dependency.
 *
 * <p>This is a conceptual example, not a working client. It does not talk to any
 * real service; the dependency name is intentionally neutral
 * ({@code "external-service"}).
 *
 * <p>It illustrates how an adapter instruments an outbound interaction:
 * <ul>
 *   <li>{@code CALL} just before invoking the dependency;</li>
 *   <li>{@code CALL_RESPONSE} when a technical response comes back;</li>
 *   <li>{@code FAIL} if the call itself fails.</li>
 * </ul>
 */
public class ExternalProviderAdapter {

    private static final Logger LOG = LoggerFactory.getLogger(ExternalProviderAdapter.class);

    private static final String DEPENDENCY = "external-service";

    /**
     * Notifies a generic external dependency about a newly created user.
     *
     * @param userId  technical identifier of the user
     * @param flowId  correlation id for the whole flow
     */
    public void notifyUserCreated(String userId, String flowId) {
        long started = LogHelper.call(LOG, this)
                .flowId(flowId)
                .dependency(DEPENDENCY)
                .method("POST")
                .field("userId", userId)
                .emitAndStart();

        try {
            String status = invokeDependency(userId);

            // CALL_RESPONSE means a technical response arrived, not that the
            // business outcome was necessarily successful.
            LogHelper.callResponse(LOG, this)
                    .flowId(flowId)
                    .dependency(DEPENDENCY)
                    .status(status)
                    .since(started)
                    .emit();
        } catch (RuntimeException e) {
            LogHelper.fail(LOG, this, "notify_external")
                    .flowId(flowId)
                    .dependency(DEPENDENCY)
                    .errorCode("ERR_DEPENDENCY")
                    .since(started)
                    .cause(e)
                    .emit();
            throw e;
        }
    }

    /**
     * Stand-in for the real dependency invocation. Returns a neutral technical
     * status string.
     */
    private String invokeDependency(String userId) {
        return "200";
    }
}
