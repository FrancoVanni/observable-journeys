# Privacy and PII

Structured logging makes it easier to be deliberate about what you record. It
does not protect you automatically: you still decide what goes into each field.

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
