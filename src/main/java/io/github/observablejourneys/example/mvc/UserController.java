package io.github.observablejourneys.example.mvc;

import io.github.observablejourneys.LogHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Example controller for the MVC example.
 *
 * <p>Conceptual example, not a real web endpoint (no web framework annotations,
 * so the project stays minimal). It shows boundary instrumentation:
 * <ul>
 *   <li>{@code ENTRY} when the request is received;</li>
 *   <li>{@code EXIT} when it completes successfully;</li>
 *   <li>{@code FAIL} if something unexpected happens.</li>
 * </ul>
 */
public class UserController {

    private static final Logger LOG = LoggerFactory.getLogger(UserController.class);

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    /**
     * Handles a request to create a user.
     *
     * @param name      neutral example user name
     * @param requestId per-request identifier (e.g. from an inbound header)
     * @param flowId    correlation id for the whole flow
     * @return the technical identifier assigned to the new user
     */
    public String createUser(String name, String requestId, String flowId) {
        long started = LogHelper.entry(LOG, this)
                .requestId(requestId)
                .flowId(flowId)
                .emitAndStart();

        try {
            String userId = userService.register(name, flowId);

            LogHelper.exit(LOG, this)
                    .requestId(requestId)
                    .flowId(flowId)
                    .result("SUCCESS")
                    .since(started)
                    .emit();
            return userId;
        } catch (RuntimeException e) {
            LogHelper.fail(LOG, this, "create_user")
                    .requestId(requestId)
                    .flowId(flowId)
                    .errorCode("ERR_INTERNAL")
                    .since(started)
                    .cause(e)
                    .emit();
            throw e;
        }
    }
}
