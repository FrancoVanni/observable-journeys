# Observable Journeys

[![CI](https://github.com/FrancoVanni/observable-journeys/actions/workflows/ci.yml/badge.svg)](https://github.com/FrancoVanni/observable-journeys/actions/workflows/ci.yml)

Logs should not be isolated messages.
They should help reconstruct the journey of a request.

## The problem

Most services have logs. Having logs is not the same as being able to explain
what happened during a request. Common issues:

- **Free-text logs** that are hard to query consistently.
- **Errors without context**: a stack trace with no request, flow, or stage.
- **The happy path is invisible**: you only log when something breaks, so you
  cannot see what a normal request looks like.
- **External calls without clear latency**: no record of how long a dependency
  took, or whether it answered at all.
- **Debugging depends on tribal knowledge**: only the person who wrote the code
  knows where to look.
- **Risk of logging sensitive data**: free-text logging makes it easy to leak
  personal data, credentials, or full payloads.

## The idea

Observable Journeys proposes a small grammar of events to represent the flow of
a request:

- `ENTRY` — a unit of work begins
- `EXIT` — a unit of work ends
- `STEP` — a meaningful step within the work
- `CALL` — an outbound call to a dependency starts
- `CALL_RESPONSE` — a technical response to that call arrived
- `WARN` — an expected, non-fatal functional case
- `FAIL` — an unexpected technical error

The central idea is not to log more, but to log with structure. A small,
consistent vocabulary makes logs queryable and lets you reconstruct a journey
from the events themselves.

Two events deserve a note because their intent is easy to confuse:

- `CALL_RESPONSE` means a **technical response arrived** from an external
  dependency. It records that the dependency answered and how long it took — it
  does **not** assert business success. A dependency answering "not found" still
  produces a `CALL_RESPONSE`.
- `WARN` marks a **problematic but expected functional case** (for example
  "already exists" or "invalid input"). It is not necessarily a technical error;
  use `FAIL` for unexpected technical failures.

## Structured output

Events are emitted through SLF4J as **human-readable structured text** by
default. The format is `[TAG] operation | key=value key=value`:

```
INFO  i.g.o.e.m.UserController - [ENTRY] UserController | requestId=a3f1c9e2 flowId=flow-001 channel=web
INFO  i.g.o.e.m.UserController - [EXIT] UserController | requestId=a3f1c9e2 flowId=flow-001 result=SUCCESS durationMs=58
```

**Machine-readable JSON** is available through the `toJson()` method on every
event. Production appenders (Logstash Encoder, CloudWatch JSON, Datadog log
pipelines) can call `toJson()` to index each field individually:

```json
{"schemaVersion":"1","timestamp":"2026-01-01T12:00:00.000Z","logTag":"ENTRY","operation":"UserController","requestId":"a3f1c9e2","flowId":"flow-001","channel":"web"}
{"schemaVersion":"1","timestamp":"2026-01-01T12:00:00.058Z","logTag":"EXIT","operation":"UserController","requestId":"a3f1c9e2","flowId":"flow-001","result":"SUCCESS","durationMs":58}
```

A `FAIL` event derives `errorType` from the attached cause and preserves the
stack trace through SLF4J:

```
ERROR i.g.o.e.h.CreateUserUseCase - [FAIL] CreateUserUseCase | flowId=flow-001 stage=persist errorCode=ERR_INTERNAL errorType=IllegalStateException
  java.lang.IllegalStateException: boom
    at ...
```

This project is a **reference implementation**, not a production logging
backend. It defines the event grammar and provides a working core; how you
route, store, and query logs depends on your infrastructure.

## Event taxonomy

| Event           | Level | When to use it                                   | Typical fields                                  |
|-----------------|-------|--------------------------------------------------|-------------------------------------------------|
| `ENTRY`         | INFO  | A unit of work starts (entrypoint, use case)     | `requestId`, `flowId`, `operation`              |
| `EXIT`          | INFO  | A unit of work ends successfully                 | `requestId`, `flowId`, `result`, `durationMs`   |
| `STEP`          | INFO  | A meaningful step within the work                | `flowId`, `stage`, `status`                     |
| `CALL`          | INFO  | An outbound call to a dependency starts          | `flowId`, `dependency`, `method`, `url`         |
| `CALL_RESPONSE` | INFO  | A technical response to a call arrived           | `flowId`, `dependency`, `status`, `durationMs`  |
| `WARN`          | WARN  | An expected, non-fatal functional case           | `flowId`, `stage`, `status`, `errorCode`        |
| `FAIL`          | ERROR | An unexpected technical error                    | `flowId`, `stage`, `errorCode`, cause           |

See [docs/event-taxonomy.md](docs/event-taxonomy.md) for details on each event.

## Example

```java
long start = LogHelper.entry(log, this)
        .requestId(requestId)
        .flowId(flowId)
        .emitAndStart();

try {
    LogHelper.step(log, "validate_input")
            .flowId(flowId)
            .status("ok")
            .emit();

    long callStart = LogHelper.call(log, this)
            .flowId(flowId)
            .dependency("external-service")
            .method("POST")
            .emitAndStart();

    String status = dependency.invoke();

    LogHelper.callResponse(log, this)
            .flowId(flowId)
            .dependency("external-service")
            .status(status)
            .since(callStart)
            .emit();

    LogHelper.exit(log, this)
            .flowId(flowId)
            .result("SUCCESS")
            .since(start)
            .emit();
} catch (RuntimeException e) {
    LogHelper.fail(log, this, "create_user")
            .flowId(flowId)
            .errorCode("ERR_INTERNAL")
            .since(start)
            .cause(e)
            .emit();
    throw e;
}
```

## Bad vs good logs

A free-text error loses almost all the context that makes a log useful:

```java
log.error("error creating user", exception);
```

The same failure as a structured event carries the flow, the stage, and a
stable error code, and still preserves the stack trace through `cause`:

```java
LogHelper.fail(log, this, "create_user")
        .flowId(flowId)
        .errorCode("ERR_INTERNAL")
        .cause(exception)
        .emit();
```

## Architecture

The standard works the same way in hexagonal and MVC architectures; only the
layer names change.

**Hexagonal:**

- entrypoint / controller → `ENTRY` / `EXIT`
- use case → `STEP` / `WARN` / `FAIL`
- adapter → `CALL` / `CALL_RESPONSE`
- repository → can be instrumented with AOP

**MVC:**

- controller → `ENTRY` / `EXIT`
- service → `STEP` / `WARN` / `FAIL`
- repository / client → `CALL` / `CALL_RESPONSE`

Runnable-style examples live under
`src/main/java/io/github/observablejourneys/example`.

## Privacy and PII

Structured logging makes it easier to be deliberate about what you log. A
built-in sanitizer runs before every event is emitted:

- **Secrets** such as `password`, `token`, `authorization`, `accessToken`,
  `refreshToken`, `sessionId`, `cardNumber`, and `cvv` are **fully redacted** to
  `"***"` — no characters leak.
- **Identifiers** such as `email`, `username`, `phone`, `dni`, and `document`
  are **partially masked** (first char + domain for emails, last 4 digits for
  numbers) — enough for debugging, not enough to identify.
- When at least one field is transformed, the event is marked with
  `sanitized=true`.

The sanitizer is a guardrail, not a complete data-loss-prevention system. Do not
rely on it to catch everything — still avoid logging values such as:

- emails
- usernames
- document numbers
- `Authorization` headers
- session keys
- tokens
- passwords
- full request or response payloads
- provider-specific sensitive data

Prefer technical, non-sensitive identifiers (`requestId`, `flowId`), a
`status`, an `errorCode`, a `stage`, and a generic `dependency` name. See
[docs/privacy-and-pii.md](docs/privacy-and-pii.md).

## Production debugging

Because events are structured, you can ask precise questions. The exact syntax
depends on your tool; conceptually:

- find everything for one request: `requestId = "..."`
- follow a whole flow: `flowId = "..."`
- find slow dependencies: `logTag = "CALL_RESPONSE" AND durationMs > 1000`
- find failures by stage: `logTag = "FAIL"` grouped by `stage`
- find failures by code: `errorCode = "ERR_DEPENDENCY"`

See [docs/production-debugging.md](docs/production-debugging.md).

## Status

This is a reference implementation, not a production-ready logging library. It
is meant to illustrate the standard clearly, not to be dropped into production
as-is.

## What this is not

Observable Journeys is a small logging convention. It does **not** replace:

- **OpenTelemetry** or distributed tracing — there is no span propagation,
  context propagation, or trace collection here.
- **Datadog, CloudWatch**, or any other observability backend — the project
  emits plain SLF4J log lines; where they go and how they are queried is your
  platform's job.
- **Metrics systems** — it does not aggregate counters, gauges, or histograms.

It is complementary: use it to make your logs structured and journey-oriented,
alongside whatever tracing and metrics stack you already run.

## How to run

```bash
mvn clean verify
```

## Documentation

- [Event taxonomy](docs/event-taxonomy.md)
- [Sample flow](docs/sample-flow.md)
- [Examples](docs/examples.md)
- [Anti-patterns](docs/anti-patterns.md)
- [Migration guide](docs/migration-guide.md)
- [Production debugging](docs/production-debugging.md)
- [Privacy and PII](docs/privacy-and-pii.md)

## License

Released under the [MIT License](LICENSE).
