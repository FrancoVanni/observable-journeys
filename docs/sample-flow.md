# Sample flow

A complete journey through a generic "Register User" flow, showing how events
appear in logs. All names are neutral.

## Successful registration

A user registers successfully. The request enters at the controller, goes
through validation, persists the user, calls an external service for
verification, and returns.

```
INFO  i.g.o.e.m.UserController         - [ENTRY] UserController | requestId=a3f1c9e2 flowId=flow-001 channel=web
INFO  i.g.o.e.h.CreateUserUseCase      - [STEP] validate_input | flowId=flow-001 status=ok
INFO  i.g.o.e.h.CreateUserUseCase      - [STEP] persist_user | flowId=flow-001 userId=usr-77012 status=ok
INFO  i.g.o.e.h.ExternalProviderAdapt  - [CALL] ExternalProviderAdapter | flowId=flow-001 dependency=external-service method=POST
INFO  i.g.o.e.h.ExternalProviderAdapt  - [CALL_RESPONSE] ExternalProviderAdapter | flowId=flow-001 dependency=external-service status=200 durationMs=312
INFO  i.g.o.e.m.UserController         - [EXIT] UserController | requestId=a3f1c9e2 flowId=flow-001 result=SUCCESS durationMs=487
```

Structured JSON available via `toJson()` for appender indexing:

```json
{"schemaVersion":"1","timestamp":"2026-01-15T14:00:01.102Z","logTag":"ENTRY","operation":"UserController","requestId":"a3f1c9e2","flowId":"flow-001","channel":"web"}
{"schemaVersion":"1","timestamp":"2026-01-15T14:00:01.108Z","logTag":"STEP","operation":"validate_input","flowId":"flow-001","status":"ok"}
{"schemaVersion":"1","timestamp":"2026-01-15T14:00:01.250Z","logTag":"STEP","operation":"persist_user","flowId":"flow-001","userId":"usr-77012","status":"ok"}
{"schemaVersion":"1","timestamp":"2026-01-15T14:00:01.255Z","logTag":"CALL","operation":"ExternalProviderAdapter","flowId":"flow-001","dependency":"external-service","method":"POST"}
{"schemaVersion":"1","timestamp":"2026-01-15T14:00:01.567Z","logTag":"CALL_RESPONSE","operation":"ExternalProviderAdapter","flowId":"flow-001","dependency":"external-service","status":"200","durationMs":312}
{"schemaVersion":"1","timestamp":"2026-01-15T14:00:01.589Z","logTag":"EXIT","operation":"UserController","requestId":"a3f1c9e2","flowId":"flow-001","result":"SUCCESS","durationMs":487}
```

## Failed registration — external dependency timeout

The same flow, but the external service responds with a 503 after 1.2 seconds.

```
INFO  i.g.o.e.m.UserController         - [ENTRY] UserController | requestId=c2e9a1b4 flowId=flow-002 channel=web
INFO  i.g.o.e.h.CreateUserUseCase      - [STEP] validate_input | flowId=flow-002 status=ok
INFO  i.g.o.e.h.CreateUserUseCase      - [STEP] persist_user | flowId=flow-002 userId=usr-88003 status=ok
INFO  i.g.o.e.h.ExternalProviderAdapt  - [CALL] ExternalProviderAdapter | flowId=flow-002 dependency=external-service method=POST
INFO  i.g.o.e.h.ExternalProviderAdapt  - [CALL_RESPONSE] ExternalProviderAdapter | flowId=flow-002 dependency=external-service status=503 durationMs=1204
ERROR i.g.o.e.h.CreateUserUseCase      - [FAIL] CreateUserUseCase | flowId=flow-002 stage=notify_external errorCode=ERR_DEPENDENCY errorType=DependencyException durationMs=1210
  com.example.DependencyException: connection timeout to external-service
    at io.github.observablejourneys.example.hexagonal.ExternalProviderAdapter.invokeDependency(...)
    at io.github.observablejourneys.example.hexagonal.ExternalProviderAdapter.notifyUserCreated(...)
    ...
```

## Warning — user already exists

An expected functional case: the user was already registered.

```
INFO  i.g.o.e.m.UserController         - [ENTRY] UserController | requestId=d4f2b1c8 flowId=flow-003 channel=mobile
INFO  i.g.o.e.h.CreateUserUseCase      - [STEP] validate_input | flowId=flow-003 status=ok
WARN  i.g.o.e.h.CreateUserUseCase      - [WARN] CreateUserUseCase | flowId=flow-003 stage=create_user status=ALREADY_EXISTS
INFO  i.g.o.e.m.UserController         - [EXIT] UserController | requestId=d4f2b1c8 flowId=flow-003 result=ALREADY_EXISTS durationMs=35
```

## PII sanitization in action

A developer logs sensitive fields by mistake. The sanitizer masks them
automatically — secrets are fully redacted, identifiers are partially masked:

```java
LogHelper.step(log, "identify_user")
        .field("email", "alice@example.com")
        .field("documentNumber", "30111222")
        .field("token", "eyJhbGciOi.payload.sig")
        .field("userId", "usr-88001")
        .flowId("flow-003")
        .emit();
```

Output:

```
INFO  i.g.o.e.h.CreateUserUseCase      - [STEP] identify_user | email=a***@example.com documentNumber=***1222 token=*** userId=usr-88001 flowId=flow-003 sanitized=true
```

Note:
- `email` → identifier, partial mask: first char + `***` + `@domain`
- `documentNumber` → identifier, last 4 digits preserved: `***1222`
- `token` → secret, fully redacted: `***` (no characters leak)
- `userId` → untouched (not a sensitive key)
- `sanitized=true` → signals that redaction was applied

## Queries this enables

With structured fields indexed by your log platform:

```
-- Reconstruct a full request
requestId = "a3f1c9e2"

-- Find slow dependencies
logTag = "CALL_RESPONSE" AND durationMs > 1000

-- Find all failures by stage
logTag = "FAIL" AND stage = "notify_external"

-- Follow a flow end to end
flowId = "flow-001"
```
