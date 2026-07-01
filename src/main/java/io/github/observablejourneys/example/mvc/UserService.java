package io.github.observablejourneys.example.mvc;

import io.github.observablejourneys.LogHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Example service layer for the MVC example.
 *
 * <p>Conceptual example showing service-level instrumentation:
 * <ul>
 *   <li>{@code STEP} for a meaningful stage;</li>
 *   <li>{@code WARN} for an expected functional case;</li>
 *   <li>{@code FAIL} for an unexpected technical error.</li>
 * </ul>
 */
public class UserService {

    private static final Logger LOG = LoggerFactory.getLogger(UserService.class);

    /**
     * Registers a user.
     *
     * @param name   neutral example user name
     * @param flowId correlation id for the whole flow
     * @return the technical identifier assigned to the new user
     */
    public String register(String name, String flowId) {
        LogHelper.step(LOG, "validate_input")
                .flowId(flowId)
                .status("ok")
                .emit();

        if (name == null || name.isBlank()) {
            LogHelper.warn(LOG, this, "register")
                    .flowId(flowId)
                    .status("INVALID_INPUT")
                    .errorCode("ERR_VALIDATION")
                    .emit();
            return null;
        }

        try {
            // Stand-in for real persistence.
            return "user-0";
        } catch (RuntimeException e) {
            LogHelper.fail(LOG, this, "register")
                    .flowId(flowId)
                    .errorCode("ERR_INTERNAL")
                    .cause(e)
                    .emit();
            throw e;
        }
    }
}
