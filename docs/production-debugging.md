# Production debugging

Structured events let you ask precise questions in production. The examples
below are **conceptual**. The real syntax depends on your log tooling; adapt
these to whatever query language it uses.

## Find everything for one request

```
requestId = "..."
```

All events sharing a `requestId` reconstruct a single request.

## Follow a whole flow

```
flowId = "..."
```

A `flowId` can span more than one request (for example, an entrypoint and the
downstream work it triggers).

## Find failures

```
logTag = "FAIL"
```

## Find slow dependencies

```
logTag = "CALL_RESPONSE" AND durationMs > 1000
```

Adjust the threshold to your latency expectations.

## Group failures by stage

```
logTag = "FAIL" GROUP BY stage
```

Useful to see where in the flow failures concentrate.

## Find failures by error code

```
errorCode = "ERR_DEPENDENCY"
```

Stable, generic error codes make it easy to track a class of problem over time.

---

These read like a generic query language similar to what log platforms offer,
but none of them are tied to a specific product. Translate the field names and
operators to your tool of choice.
