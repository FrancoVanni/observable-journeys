# Event taxonomy

This document defines the events that make up the Observable Journeys standard.
Each event has a fixed log level and a small set of typical fields. Four fields
are always present on every event: `schemaVersion`, `timestamp` (ISO-8601, UTC),
`logTag` (the event type), and `operation` (the logical unit of work). Events
are emitted as a single JSON object per event.

A note on `CALL_RESPONSE`: it means a **technical response arrived** from an
external dependency, not that the business outcome was successful. A dependency
that answers with a "not found" status still produces a `CALL_RESPONSE`. Use
`WARN` or `FAIL` to express the business or technical meaning of that response
when needed.

A note on `WARN`: it marks a **problematic but expected functional case** (for
example "already exists" or "invalid input"). It is not necessarily a technical
error — reserve `FAIL` for unexpected technical failures.

---

## ENTRY

Level: `INFO`

A unit of work begins: an incoming request at an entrypoint, or the start of a
use case.

- **When to use it:** at the boundary where work starts, paired with `EXIT`.
- **When not to use it:** for internal steps (use `STEP`), or inside tight loops.
- **Typical fields:** `requestId`, `flowId`, `operation`.

```java
long start = LogHelper.entry(log, this)
        .requestId(requestId)
        .flowId(flowId)
        .emitAndStart();
```

---

## EXIT

Level: `INFO`

A unit of work ends successfully. Usually carries the duration measured from the
matching `ENTRY`.

- **When to use it:** when the work completes normally.
- **When not to use it:** to report errors (use `FAIL`).
- **Typical fields:** `requestId`, `flowId`, `result`, `durationMs`.

```java
LogHelper.exit(log, this)
        .flowId(flowId)
        .result("SUCCESS")
        .since(start)
        .emit();
```

---

## STEP

Level: `INFO`

A meaningful step within a unit of work, such as validation or persistence.

- **When to use it:** for stages that help explain the flow.
- **When not to use it:** for every line of code; only where it adds value.
- **Typical fields:** `flowId`, `stage`, `status`.

```java
LogHelper.step(log, "validate_input")
        .flowId(flowId)
        .status("ok")
        .emit();
```

---

## CALL

Level: `INFO`

An outbound call to a dependency is about to start.

- **When to use it:** right before invoking an external dependency, paired with
  `CALL_RESPONSE`.
- **When not to use it:** for in-process method calls.
- **Typical fields:** `flowId`, `dependency`, `method`, `url`.

```java
long callStart = LogHelper.call(log, this)
        .flowId(flowId)
        .dependency("external-service")
        .method("POST")
        .emitAndStart();
```

---

## CALL_RESPONSE

Level: `INFO`

A technical response to an outbound call arrived. This records that the
dependency answered and how long it took. It does **not** assert business
success.

- **When to use it:** when a response (any response) comes back from a
  dependency.
- **When not to use it:** when the call never completed (use `FAIL`).
- **Typical fields:** `flowId`, `dependency`, `status`, `durationMs`.

```java
LogHelper.callResponse(log, this)
        .flowId(flowId)
        .dependency("external-service")
        .status(status)
        .since(callStart)
        .emit();
```

---

## WARN

Level: `WARN`

An expected, non-fatal functional case: the flow did not complete the happy
path, but nothing technically broke.

- **When to use it:** for expected outcomes worth noticing (e.g. "already
  exists", "invalid input").
- **When not to use it:** for unexpected technical failures (use `FAIL`).
- **Typical fields:** `flowId`, `stage`, `status`, `errorCode`.

```java
LogHelper.warn(log, this, "create_user")
        .flowId(flowId)
        .status("ALREADY_EXISTS")
        .emit();
```

---

## FAIL

Level: `ERROR`

An unexpected technical error. When a cause is attached, the stack trace is
preserved.

- **When to use it:** for exceptions and unexpected failures.
- **When not to use it:** for expected functional cases (use `WARN`).
- **Typical fields:** `flowId`, `stage`, `errorCode`, cause.

```java
LogHelper.fail(log, this, "persist_user")
        .flowId(flowId)
        .errorCode("ERR_INTERNAL")
        .cause(e)
        .emit();
```

---

## Common fields

| Field          | Meaning                                              |
|----------------|------------------------------------------------------|
| `schemaVersion`| Event schema version (always present)                |
| `timestamp`    | Event creation time, ISO-8601 UTC (always present)   |
| `logTag`       | Event type (always present)                          |
| `operation`    | Logical unit of work (always present)                |
| `requestId`    | Per-request identifier                               |
| `flowId`       | Correlation id spanning a whole flow                 |
| `journeyId`    | Correlation id spanning multiple flows, if needed    |
| `traceId`      | Distributed trace identifier, if available           |
| `stage`        | Named stage within the work                          |
| `status`       | Technical or functional status string                |
| `result`       | Outcome of a completed unit of work                  |
| `errorCode`    | Stable, generic error code                           |
| `errorType`    | Simple class name of an attached cause (FAIL)        |
| `dependency`   | Generic name of an external dependency               |
| `method`       | Operation/verb used to call a dependency             |
| `url`          | Target location of a dependency call                 |
| `durationMs`   | Elapsed time in milliseconds (set via `since(...)`)  |
| `sanitized`    | `true` when at least one field was sanitized         |
