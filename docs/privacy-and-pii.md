# Privacy and PII

Structured logging makes it easier to be deliberate about what you record. A
basic sanitizer is applied automatically, but it does not protect you
completely: you still decide what goes into each field.

## Built-in sanitizer

Before an event is emitted, its fields pass through a sanitizer
(`io.github.observablejourneys.sanitize`). The sanitizer distinguishes between
two categories of sensitive data:

**Secrets** — values that must never be partially revealed. Always fully
redacted to `"***"`, regardless of mode. No first/last character leaks:
`password`, `token`, `authorization`, `accessToken`, `refreshToken`,
`sessionId`, `cardNumber`, `cvv`.

**Identifiers** — values that identify a person, where partial masking is
acceptable for debugging:
`email`, `username`, `phone`, `dni`, `document`.

Partial masking rules for identifiers:
- Email: first char + `***` + `@domain` → `j***@example.com`
- Numeric (≥4 digits): `***` + last 4 → `***1222`
- Short (≤3 chars): full `***`
- Generic: first char + `***` + last char → `j***e`

A `HASH` mode is also available (stable SHA-256, non-reversible) for identifiers.
Secrets are always `"***"` even in HASH mode.

When at least one field is transformed, the event gains `sanitized=true`.

Usually-safe keys are left untouched, including: `channel`, `result`, `status`,
`errorCode`, `provider`, `durationMs`, `journey`, `journeyId`,
`flowId`, `requestId`, `traceId`, `stage`, `operation`.

The sanitizer is a **guardrail, not a guarantee**. It only catches known key
names; it will not detect a secret placed under an unexpected key or embedded in
a larger string. Treat it as a safety net on top of careful logging, not a
replacement for it.

## What not to log

Do not log values such as:

- emails
- usernames
- document numbers
- `Authorization` headers
- session keys
- tokens
- passwords
- full request or response payloads
- provider-specific sensitive data

## A simple rule

> If a field identifies a real person, authenticates a request, exposes a
> provider contract, or contains a full payload, do not log it directly.

## Alternatives

Instead of sensitive values, log:

- **technical, non-sensitive identifiers** — `requestId`, `flowId`, a generated
  `userId`;
- **a `status`** — a short technical or functional outcome;
- **an `errorCode`** — a stable, generic code (e.g. `ERR_VALIDATION`);
- **a `stage`** — where in the flow you are;
- **a generic `dependency` name** — e.g. `external-service`, not a real
  provider name or hostname;
- **masked values** — only if strictly necessary, and only enough to debug
  (e.g. last digits), never the full value.

## Example

Avoid:

```java
log.info("creating user email=" + email + " token=" + token);
```

Prefer:

```java
LogHelper.step(log, "persist_user")
        .flowId(flowId)
        .status("ok")
        .field("userId", userId)
        .emit();
```
