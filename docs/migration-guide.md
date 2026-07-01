# Migration guide

How to adopt the standard in an existing service. The goal is incremental
adoption: you do not need to migrate everything at once. Start with one flow,
learn from it, then repeat.

## 1. Identify entrypoints

Find where work enters the service: controllers, message consumers, scheduled
jobs. These are where `ENTRY` / `EXIT` belong.

## 2. Add ENTRY / EXIT

Emit `ENTRY` when work starts and `EXIT` when it finishes successfully. Use
`emitAndStart()` on `ENTRY` and pass the returned timestamp to `since(...)` on
`EXIT` to capture duration.

## 3. Identify relevant steps

Within each flow, find the stages that actually help explain what happened
(validation, persistence, key branches).

## 4. Add STEP only where it adds value

Do not log every line. A `STEP` should answer a question you would otherwise
have to guess at during debugging.

## 5. Instrument external dependencies

Wrap outbound calls with `CALL` and `CALL_RESPONSE`. Record `dependency`,
`method`, and `durationMs`. Remember `CALL_RESPONSE` means a technical response
arrived, not business success.

## 6. Classify errors with FAIL

Replace ad-hoc `log.error(...)` calls with `FAIL`, attaching the cause and a
stable, generic `errorCode`.

## 7. Separate expected functional cases with WARN

Cases like "already exists" or "invalid input" are expected. Log them as `WARN`,
not `FAIL`, so real failures stay visible.

## 8. Review PII

Before shipping, check that no event logs personal data, credentials, headers,
or full payloads. See [privacy-and-pii.md](privacy-and-pii.md).

## 9. Add operational queries

Once events are structured, write the queries you will actually use in
production (by `requestId`, `flowId`, `errorCode`, slow `CALL_RESPONSE`). See
[production-debugging.md](production-debugging.md).

## 10. Iterate flow by flow

Move on to the next flow. Migrating everything in one pass is risky and hard to
review; incremental adoption keeps the change reviewable and lets the
conventions settle.
