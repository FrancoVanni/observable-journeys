# Anti-patterns

Common logging mistakes and how the standard addresses them. Each example is
generic.

## Free-text logs that cannot be queried

Bad:

```java
log.info("user created ok for request " + requestId);
```

Good:

```java
LogHelper.exit(log, this)
        .requestId(requestId)
        .flowId(flowId)
        .result("SUCCESS")
        .emit();
```

## Errors without context

Bad:

```java
log.error("error creating user", exception);
```

Good:

```java
LogHelper.fail(log, this, "create_user")
        .flowId(flowId)
        .errorCode("ERR_INTERNAL")
        .cause(exception)
        .emit();
```

## Logging PII

Bad:

```java
log.info("creating user email=" + email + " name=" + fullName);
```

Good: log a technical identifier and a status instead.

```java
LogHelper.step(log, "persist_user")
        .flowId(flowId)
        .status("ok")
        .field("userId", userId)
        .emit();
```

## Not measuring latency

Bad: a call with no timing, so you cannot tell a slow dependency from a fast one.

```java
String status = dependency.invoke();
log.info("dependency answered");
```

Good: pair `CALL` and `CALL_RESPONSE` and record `durationMs`.

```java
long callStart = LogHelper.call(log, this)
        .dependency("external-service")
        .emitAndStart();

String status = dependency.invoke();

LogHelper.callResponse(log, this)
        .dependency("external-service")
        .status(status)
        .since(callStart)
        .emit();
```

## Not distinguishing WARN from FAIL

Bad: logging an expected functional case as an error, drowning real failures.

```java
log.error("user already exists");
```

Good: an expected case is a `WARN`, an unexpected technical error is a `FAIL`.

```java
LogHelper.warn(log, this, "create_user")
        .status("ALREADY_EXISTS")
        .emit();
```

## Logging the full payload

Bad:

```java
log.info("request payload: " + requestBody);
```

Good: log only the non-sensitive fields you actually need to debug, by key.

```java
LogHelper.step(log, "validate_input")
        .flowId(flowId)
        .status("ok")
        .emit();
```

## Not using correlation identifiers

Bad: events with no `requestId` or `flowId`, impossible to stitch together.

Good: carry `requestId` and `flowId` through the flow so every event can be
correlated.
