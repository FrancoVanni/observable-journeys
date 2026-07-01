# Examples

Short, conceptual Java snippets. They use generic names only: `flowId`,
`requestId`, `external-service`, and error codes `ERR_DEPENDENCY`,
`ERR_VALIDATION`, `ERR_INTERNAL`.

Full versions live under
`src/main/java/io/github/observablejourneys/example`.

## Entrypoint / controller: ENTRY and EXIT

```java
long start = LogHelper.entry(log, this)
        .requestId(requestId)
        .flowId(flowId)
        .emitAndStart();

String userId = userService.register(name, flowId);

LogHelper.exit(log, this)
        .requestId(requestId)
        .flowId(flowId)
        .result("SUCCESS")
        .since(start)
        .emit();
```

## Use case: STEP

```java
LogHelper.step(log, "validate_input")
        .flowId(flowId)
        .status("ok")
        .emit();

LogHelper.step(log, "persist_user")
        .flowId(flowId)
        .status("ok")
        .field("userId", userId)
        .emit();
```

## External adapter: CALL and CALL_RESPONSE

```java
long callStart = LogHelper.call(log, this)
        .flowId(flowId)
        .dependency("external-service")
        .method("POST")
        .emitAndStart();

String status = dependency.invoke();

// CALL_RESPONSE: a technical response arrived (not necessarily a success).
LogHelper.callResponse(log, this)
        .flowId(flowId)
        .dependency("external-service")
        .status(status)
        .since(callStart)
        .emit();
```

## Error: FAIL

```java
try {
    // ...
} catch (RuntimeException e) {
    LogHelper.fail(log, this, "create_user")
            .flowId(flowId)
            .errorCode("ERR_INTERNAL")
            .cause(e)
            .emit();
    throw e;
}
```

## Expected functional case: WARN

```java
if (userRepository.exists(name)) {
    LogHelper.warn(log, this, "create_user")
            .flowId(flowId)
            .status("ALREADY_EXISTS")
            .emit();
    return null;
}
```
