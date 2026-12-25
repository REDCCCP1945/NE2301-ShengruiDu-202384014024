# Chain of Responsibility — Study and Proof of Concept

**杜晟瑞 · Shengrui Du (StevenDu) · 学号 202384014024**

**NE2301 Object-Oriented Design · 网络工程专业 2301 班（特莱恩工学院 2023 级）**

| Item | Value |
| --- | --- |
| Repository studied | <https://github.com/iluwatar/java-design-patterns> |
| Pattern chosen | **Chain of Responsibility** (behavioral, Gang of Four) |
| Reference implementation | [`chain-of-responsibility/`](https://github.com/iluwatar/java-design-patterns/tree/master/chain-of-responsibility) |
| Reference version studied | `master`, 8 source files under `src/main/java/com/iluwatar/chain` |
| This deliverable | An original HTTP filter-chain POC in plain Java 17 |
| Build | `javac` only — no Maven, no third-party dependency |
| Verified | 20 executable checks, all passing (section 8) |

---

## 1. The assignment

1. Find the repository <https://github.com/iluwatar/java-design-patterns>.
2. Choose one pattern, study it, and implement it as a proof of concept with an example of my
   own — not a copy of the reference code.
3. Push the implementation to GitHub.

This document is the written part of that submission: what I read in the reference repository,
what I concluded, what I built instead, and the evidence that it behaves as claimed.

---

## 2. What the pattern is

**Intent (GoF).** Avoid coupling the sender of a request to its receiver by giving more than one
object a chance to handle the request. Chain the receiving objects and pass the request along the
chain until an object handles it.

**The four participants.**

| Participant | Responsibility |
| --- | --- |
| `Handler` | Declares an interface for handling requests, and usually a way to reach the successor |
| `ConcreteHandler` | Handles the requests it is responsible for; forwards the rest |
| `Client` | Submits the request to the first handler in the chain |
| *Request* | The message that travels along the chain |

**Why the pattern exists.** Without it, the sender must know which object will handle its request.
That knowledge hard-codes the routing decision into the caller. With it, the caller knows one
entry point and nothing else; the decision lives inside the handlers, and the set of handlers can
be changed by configuration rather than by editing the caller.

The pattern is recognizable by one structural detail: **a handler holds a reference of the
handler type, not of a concrete handler class.** In this POC that field is
[`RequestHandler.next`](src/main/java/com/ne2301/designpattern/chain/core/RequestHandler.java).

---

## 3. How the reference repository implements it

`iluwatar/java-design-patterns` implements this pattern with the *Orc King* example: the king
shouts an order, and a commander, an officer and a soldier each react to the orders they are
responsible for.

The eight files are:

```
App.java            demo entry point
OrcKing.java        gives the orders, holds the handlers
OrcCommander.java   handles DEFEND_CASTLE
OrcOfficer.java     handles TORTURE_PRISONER
OrcSoldier.java     handles COLLECT_TAX
Request.java        the message
RequestHandler.java the handler interface
RequestType.java    the three order kinds
```

The contract, quoted in shape from `RequestHandler.java`:

```java
boolean canHandleRequest(Request req);
int     getPriority();
void    handle(Request req);
String  name();
```

And the dispatch in `OrcKing.makeRequest`:

```java
handlers.stream()
        .sorted(Comparator.comparing(RequestHandler::getPriority))
        .filter(handler -> handler.canHandleRequest(req))
        .findFirst()
        .ifPresent(handler -> handler.handle(req));
```

**Two things I noticed while reading this, because they shaped my own implementation.**

1. **The chain is a sorted list, not a linked chain.** No handler ever calls the next one.
   `OrcKing` sorts by priority, takes the first handler that says `canHandleRequest`, and stops.
   So the "chain" is expressed by a collection plus a comparator, not by `setNext`.

2. **Exactly one handler acts.** Because of `findFirst`, `DEFEND_CASTLE` reaches only the
   commander. The officer and the soldier are alternatives, not stages.

That is a legitimate reading of the pattern — it is the *dispatcher* reading. It answers the
question "**which one** object is responsible for this request?". It is also the reading the
pattern's other name, *Chain of Command*, suggests.

---

## 4. The variant I chose, and why

The other reading of the same intent is the *pipeline*: every link must be given a chance, and a
request only reaches the domain logic if all of them consent. This is how the pattern is actually
used in production Java:

- `javax.servlet.Filter#doFilter` — a servlet request passes through a filter chain
- Netty's `ChannelPipeline`
- Express-style middleware
- `java.util.logging.Logger` propagating a record up the logger hierarchy

The difference matters, so I want to be explicit rather than pretend the two are the same:

| | iluwatar (dispatcher) | this POC (pipeline) |
| --- | --- | --- |
| Chain representation | `List<RequestHandler>` + `Comparator` | `next` field per handler |
| Who decides the order | `getPriority()` at dispatch time | assembly order at construction time |
| How many handlers act | exactly one (`findFirst`) | any number; each may act or pass |
| Forwarding | none; the king calls the chosen handler | `handleNext(request)`, called by the handler |
| Typical use | protocol/command routing | request filters, middleware, approval stages |

I picked the pipeline variant because (a) it is the variant the modern Java APIs use, and (b) it
exercises the part of the pattern the dispatcher variant skips — a handler that must wrap the
call to its successor, which is the only way to implement caching correctly.

I kept the reference's good idea of naming handlers and tracing which one acted.

---

## 5. My POC: a request-filter chain for the heritage API

**Domain.** The NE2301 coursework project is a Qiang-heritage question-answering API. A public
face of that API still needs authentication, abuse control, payload validation and caching. Those
four concerns are cross-cutting: none of them belongs to "answer a heritage question", yet all of
them must run before it. That is exactly the situation the pattern was designed for.

### 5.1 Structure

```mermaid
classDiagram
    class RequestHandler {
        <<abstract>>
        -RequestHandler next
        +setNext(RequestHandler) RequestHandler
        +name() String
        +handle(HttpRequest) HttpResponse
        +hasNext() boolean
        #handleNext(HttpRequest) HttpResponse
    }

    class Pipeline {
        -RequestHandler head
        +of(RequestHandler, RequestHandler...) Pipeline$
        +handle(HttpRequest) HttpResponse
        +describe() String
    }

    class AuthHandler
    class RateLimitHandler
    class ValidationHandler
    class CacheHandler
    class BackendHandler

    class HttpRequest {
        <<immutable>>
    }
    class HttpResponse

    Pipeline o-- RequestHandler : entry point
    RequestHandler --> RequestHandler : next
    RequestHandler <|-- AuthHandler
    RequestHandler <|-- RateLimitHandler
    RequestHandler <|-- ValidationHandler
    RequestHandler <|-- CacheHandler
    RequestHandler <|-- BackendHandler
    RequestHandler ..> HttpRequest : receives
    RequestHandler ..> HttpResponse : produces
```

### 5.2 Participants, mapped

| GoF participant | This POC |
| --- | --- |
| `Handler` | `core/RequestHandler` — abstract, owns `next`, offers `handleNext()` |
| `ConcreteHandler` | `handler/AuthHandler`, `RateLimitHandler`, `ValidationHandler`, `CacheHandler`, `BackendHandler` |
| `Client` | `App` and `SelfTest`, through `core/Pipeline` |
| Request | `http/HttpRequest` (immutable) |
| Response | `http/HttpResponse` |

`Pipeline` is a small addition that the GoF description leaves implicit. It is the assembly point
and the analogue of `FilterChain`: it links the handlers, exposes one `handle()` entry point, and
can print its own order. The client cannot see how long the chain is.

### 5.3 The five links

| Link | Answers with | Passes on when |
| --- | --- | --- |
| `auth` | `401` when the bearer token is absent or unknown | the token is in the accepted set |
| `rate-limit` | `429` + `Retry-After` when the client used its quota | the client is inside the sliding window |
| `validate` | `400` when a write is not JSON or has an empty body | the payload shape is acceptable |
| `cache` | `200` from memory with `X-Cache: HIT` on a repeat read | the read is not cached (`MISS`) |
| `backend` | `200` with the domain payload — terminal, no successor | never (no successor) |

### 5.4 The one place the design earns its keep

`CacheHandler` is the reason `handle()` returns a response instead of `void`:

```java
protected HttpResponse handleNext(HttpRequest request);
```

Because a handler receives its successor's response, the cache link can inspect it *after* the
backend produced it, store it, and then add its own `X-Cache` marker to the copy the caller sees:

```java
Trace.log(name(), "MISS", key + " delegated downstream");
HttpResponse response = handleNext(request);
if (response.successful()) {
    cache.put(key, response.copy());   // stores the response without the marker
}
return response.header("X-Cache", "MISS");
```

This before/after wrapping is exactly the shape of `Filter#doFilter`. With the dispatcher variant
of section 3 it cannot be expressed at all, because no handler ever sees the next one's work.

---

## 6. Behaviour, as actually printed

Build and run instructions are in section 7; the text below is copied from a real run of
`.\run.ps1`.

```text
================================================================
 Chain of Responsibility - Proof of Concept
 NE2301 Object-Oriented Design / Shengrui Du / 202384014024
 Pattern studied from github.com/iluwatar/java-design-patterns
================================================================

----------------------------------------------------------------
 Scenario 1 - authenticated read, then the same read again
----------------------------------------------------------------
Chain: auth -> rate-limit -> validate -> cache -> backend

[1a] GET /api/heritage/silk
    auth        PASS   bearer token accepted
    rate-limit  PASS   1/5 in the current window
    validate    PASS   GET payload accepted
    cache       MISS   GET /api/heritage/silk delegated downstream
    backend     OK     invocation #1 produced the payload for GET /api/heritage/silk
    cache       STORE  GET /api/heritage/silk cached with status 200
  => 200  {"entity":"Qiang embroidery","records":3,"requestedBy":"backend"}   X-Cache=MISS

[1b] GET /api/heritage/silk
    auth        PASS   bearer token accepted
    rate-limit  PASS   2/5 in the current window
    validate    PASS   GET payload accepted
    cache       HIT    GET /api/heritage/silk served from memory, backend not called
  => 200  {"entity":"Qiang embroidery","records":3,"requestedBy":"backend"}   X-Cache=HIT
Backend invocations through this chain: 1

----------------------------------------------------------------
 Scenario 2 - no bearer token
----------------------------------------------------------------
Chain: auth -> rate-limit -> validate -> cache -> backend

[2a] GET /api/heritage/silk
    auth        BLOCK  401 unauthorized for GET /api/heritage/silk
  => 401  {"error":"missing or invalid bearer token"}
Backend invocations through this chain: 0  (the request never arrived)
```

Two properties are visible in that trace and neither is a coincidence:

- In scenario 1 the second read stops at `cache`; the `backend` line is absent from `[1b]`, and
  the counter at the end of the scenario stays at `1`.
- In scenario 2 the trace ends at `auth`. Although four handlers are configured, none of them
  ran. The backend counter says `0`, so the request provably never reached the domain logic.

The closing table of the run, covering all five chains:

```text
step   request                      status  note
1a     GET /api/heritage/silk          200  X-Cache=MISS
1b     GET /api/heritage/silk          200  X-Cache=HIT
2a     GET /api/heritage/silk          401  -
3a     POST /api/heritage/silk         400  -
4.1    GET /api/heritage/silk          200  -
4.2    GET /api/heritage/silk          200  -
4.3    GET /api/heritage/silk          200  -
4.4    GET /api/heritage/silk          200  -
4.5    GET /api/heritage/silk          200  -
4.6    GET /api/heritage/silk          429  -
4.7    GET /api/heritage/silk          429  -
5a     GET /api/heritage/public        200  X-Cache=MISS
```

Scenario 4 sends seven reads from one address with a quota of five: five `200`, then two `429`,
and the backend counter is `5` rather than `7`.

Scenario 5 assembles `validate -> cache -> backend` — the same classes, no auth link — and the
anonymous read succeeds. Nothing in the handlers changed; only the assembly did.

---

## 7. Build and run

Requirements: JDK 17 or newer. Nothing else — there is no build file, no dependency, no
test framework.

```bash
# Windows (PowerShell)
.\run.ps1          # demo
.\run.ps1 -Test    # demo followed by the self-tests

# macOS / Linux
chmod +x run.sh
./run.sh           # demo
./run.sh --test    # demo followed by the self-tests
```

Both scripts compile `src/main/java` into `out/` with `javac -encoding UTF-8` and then run
`com.ne2301.designpattern.chain.App`.

Layout:

```text
NE2301_ShengruiDu_StevenDu_202384014024_DesignPattern/
├── README.md                  this document
├── run.ps1 / run.sh           compile and run with the JDK only
└── src/main/java/com/ne2301/designpattern/chain/
    ├── App.java               five demo scenarios
    ├── SelfTest.java          20 executable checks
    ├── Requests.java          demo request factory
    ├── core/
    │   ├── RequestHandler.java   the Handler participant
    │   ├── Pipeline.java         chain assembly + single entry point
    │   └── Trace.java            aligned trace output
    ├── http/
    │   ├── HttpRequest.java      immutable request
    │   └── HttpResponse.java     response, mutable on the way back
    └── handler/
        ├── AuthHandler.java
        ├── RateLimitHandler.java
        ├── ValidationHandler.java
        ├── CacheHandler.java
        └── BackendHandler.java   terminal handler + invocation counter
```

---

## 8. Verification

The POC has no JUnit dependency, so `SelfTest` is a hand-written harness that exits with status
`1` on the first failing run, which lets the run script fail the build. Every check constructs
fresh handlers, because the limiter and the cache hold state.

Real output of `.\run.ps1 -Test`:

```text
Self-test: Chain of Responsibility POC

  PASS  anonymous read returns 401
  PASS  anonymous read never reaches the backend
  PASS  authenticated read returns 200
  PASS  authenticated read reaches the backend exactly once
  PASS  non-JSON write returns 400
  PASS  non-JSON write never reaches the backend
  PASS  empty JSON body returns 400
  PASS  empty body never reaches the backend
  PASS  first read is a cache miss
  PASS  second read is a cache hit
  PASS  cache hit does not call the backend again
  PASS  write response carries no cache marker
  PASS  two identical writes reach the backend twice
  PASS  request beyond the quota returns 429
  PASS  only the requests inside the quota reach the backend
  PASS  setNext returns the attached successor
  PASS  head reports a successor
  PASS  terminal handler has no successor
  PASS  describe keeps the assembly order
  PASS  a chain without the auth link serves anonymous traffic

----------------------------------------------------------------
 20 passed, 0 failed, 20 checks
 RESULT: ALL SELF-TESTS PASSED
----------------------------------------------------------------
```

The backend-invocation checks matter more than the status-code checks. A wrong implementation
that returns `401` on the way *out* of the chain would pass a status-only test while still having
executed the domain logic. Counting invocations is what distinguishes a real short-circuit from a
cosmetic one.

---

## 9. What the pattern bought, and what it cost

**Bought.**

- The client never names a concrete handler. `App` calls `pipeline.handle(request)`; the routing
  is configuration.
- Responsibilities are separated by concern, one class each, with no cross-imports between
  handlers. Adding a fifth link touches no existing handler.
- The chain is assembled per route. Scenario 5 reuses the same classes for a different policy.
- Each link is testable alone by giving it a stub successor.

**Cost.**

- Control flow is implicit. Reading `AuthHandler` does not tell you what runs next; you must read
  the assembly in `App` or call `Pipeline.describe()`. This is the usual complaint about the
  pattern and it is fair.
- A request that passes every link costs one call per link. For five links that is nothing; for
  fifty it would show up.
- A missing terminal handler silently produces `IllegalStateException` at runtime rather than a
  compile error, because the chain is wiring, not types.
- Stateful links tie the chain to a lifecycle. `RateLimitHandler` and `CacheHandler` are only
  correct because each pipeline owns its instances.

---

## 10. Deliberate limitations

These are properties of this POC, not hypothetical risks:

- **No HTTP server.** `HttpRequest` and `HttpResponse` are hand-rolled value objects. The point is
  the chain, not the transport.
- **The cache is unbounded and has no TTL.** It is a `HashMap` with no eviction and no thread
  safety. A real cache would be `ConcurrentHashMap` with a size bound and a time bound, or an
  external store.
- **The rate limiter is per-instance and in-memory.** Its sliding window is correct for a single
  process; behind two replicas the quota would double. A real limiter keeps counters in Redis.
- **Authentication is a static token set.** There is no signature check, no expiry and no
  revocation. `AuthHandler` is a placeholder for a real identity provider.
- **Only `GET` responses are cached, keyed by method and path.** Headers, query strings and
  identity are not part of the key.
- **`Trace` has a global static switch.** That is convenient for one demo process and wrong for a
  library; a real project would inject a logger.
- **No concurrency test.** Handlers are exercised on a single thread, so the stateful links are
  not proven thread-safe — because they are not.

---

## 11. References

- Gamma, Helm, Johnson, Vlissides. *Design Patterns: Elements of Reusable Object-Oriented
  Software.* Addison-Wesley, 1994 — the Chain of Responsibility chapter.
- Freeman et al. *Head First Design Patterns*, 2nd edition. O'Reilly, 2020.
- Ilkka Seppälä et al. *java-design-patterns*,
  <https://github.com/iluwatar/java-design-patterns> — `chain-of-responsibility` module, studied
  as the reference implementation.
- Java Platform SE 17, `javax.servlet.Filter#doFilter` — the production shape of this pattern.
- Netty `ChannelPipeline` — the same idea applied to network I/O.
