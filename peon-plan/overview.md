# Plan — Fix HTTP 500 "proxy error: Failed to read connection" on chat/stream requests

## 1. Context (why this change is needed)
`LlmClient.stream()` throws `java.io.IOException: HTTP 500: proxy error: Failed to read connection` from line 86 (`if (code != 200) throw ...`). It happens during streaming chat as the conversation grows, and even a tiny request body in `docs/500-proxy-error.json` reproduces it. The wording `"proxy error"` is **not** produced by JRE `HttpURLConnection` nor present anywhere in Agentium source → it comes from llama.cpp's own `/v1/chat/completions` error payload, not an external proxy.

Root cause hypothesis (to be confirmed by the logged body): raw `java.net.HttpURLConnection` sends the POST request **without an explicit `Content-Length`** and without guaranteed header consistency. When the actual bytes written to the socket differ from what llama.cpp expects to read, it aborts mid-stream → HTTP 500 "Failed to read connection". This is independent of message size (consistent with a small body still failing). Fix = correct request framing in `HttpUrlConnectionBuilder`.

## 2. Design decisions
- **Where the fix lives:** `agentium.core.client.HttpUrlConnectionBuilder.open()` — it already owns all HTTP wiring (timeouts, methods) and is the single dependency of both `LlmClient.listModels()` and `stream()`. Adding header/length logic here keeps `LlmClient` thin and respects SRP.
- **What to add:** explicitly set request headers before writing the body:
  - `Content-Type: application/json` (currently absent → llama.cpp may misparse).
  - `Content-Length: <bodyBytes.length>` so declared length matches actual bytes sent.
  - Keep existing `Authorization`, `stream: true`, `Connection: close`.
- **Diagnosis hook:** log the raw error body when a non-200 occurs, via an injectable logger (no `e.printStackTrace()` in production paths — that's already present at LlmClient.java:98 and must be replaced). This turns "proxy error" into a diagnosable message.
- **No new classes/libraries.** Uses only existing `HttpURLConnection` API + JDK logging. Consistent with the project (Gson-only, no Apache HttpClient).

## 3. Architecture / data flow
Dependency direction stays inward: UI → ChatService → LlmClient → HttpUrlConnectionBuilder → socket. No boundary crossed.

```mermaid
sequenceDiagram
    participant U as ChatView
    participant C as ChatService
    participant L as LlmClient
    participant B as HttpUrlConnectionBuilder
    participant S as llama.cpp (http://llama:8080)
    U->>C: chat(msg, onDelta)
    C->>L: stream(request, onEvent)
    L->>B: open(url)      %% <-- add Content-Type + Content-Length here
    B->>S: POST /v1/chat/completions {Content-Length set}
    S-->>L: 200 SSE stream ... or 500 {"error": "..."} 
    alt 200
        L->>L: readAll(getInputStream()) -> SseReader
        L-->>C: responses (token-by-token via onEvent)
    else non-200
        L->>L: log(readErrorBody(conn))   %% new diagnosis
        L-->>C: IOException with descriptive message
    end
```

## 4. Affected files / packages
| Path | Change |
|------|--------|
| `src/main/agentium/core/client/HttpUrlConnectionBuilder.java` | **Modify** — set `Content-Type`, `Content-Length` in `open()` (or a dedicated method used only for POST). |
| `src/main/agentium/core/client/LlmClient.java` | **Modify** — replace `e.printStackTrace()` at line 98 with the injected logger; optionally log error body on non-200. |
| `src/test/agentium/core/client/FakeHttpURLConnection.java` | **Modify** — assert/verify headers + Content-Length are set (currently unused fields `lineCount`, `maxLines` can be leveraged). |
| `src/test/agentium/core/client/LlmClientStreamTest.java` | **Add tests** — non-200 carries logged error body; large/small body both framed with correct Content-Length. |

Unchanged: `LlmClient.stream()` core loop, `SseReader`, `Settings`, `ChatService`, `ChatView`.

## 5. Rules & constraints (must respect)
- AGENTS.md conventions: tabs only (`\t`), no obvious comments, SRP, CamelCase `test*` methods + public, Fake-based mocking (no reflection).
- Only Eclipse file tools for I/O; workspace-relative paths `/Agentium/...`.
- Preserve OpenAI-compatible request shape and the SSE contract.
- Keep `Connection: close` behavior. Do not introduce static state.

## 6. BDD acceptance criteria → tests
1. **Happy path streaming (existing).** GIVEN a fake returning SSE lines + `[DONE]`, WHEN `client.stream()` runs, THEN collector receives all events and last is done. — maps to existing `testStreamReceivesAllEvents` / `testStreamDoneDeliveredToCallback`.
2. **Non-200 surfaces the endpoint error body.** GIVEN fake returns 500 with body `"proxy error: Failed to read connection"`, WHEN `client.stream()` runs, THEN it throws IOException whose message contains both "HTTP 500" and the logged proxy text (new test). — new ID for this increment.
3. **Content-Length matches actual bytes.** GIVEN a request serialized by Gson, WHEN built through `HttpUrlConnectionBuilder.open()`, THEN the connection carries `Content-Length == bodyBytes.length` (new Fake assertion; new/updated unit test).
4. **Small vs large body both framed identically.** GIVEN tiny (`500-proxy-error.json`) and large bodies, WHEN sent via builder, THEN Content-Length is correct for each (parametrized test) — proves the fix isn't size-dependent.

## 7. Test strategy
- Run with `eclipseRunJavaTests projectName=Agentium usePluginTest=false errorCount=20` (per AGENTS.md; OSGi framework NOT needed for pure client tests).
- Extend `FakeHttpURLConnection` to capture headers and verify `Content-Length`. Reuse existing fakes (`FakeHttpUrlConnectionBuilder`, `FakeSettings`).
- Keep tests in one class per feature so the stream/client suite runs together.
- No retries/timeouts/cancellation injection needed here — Stop behavior already handled by `stopCurrentRequest()`/`currentConnection`; leave untouched to avoid scope creep.

## 8. Open questions (resolver inline)
1. **Confirm root cause before coding:** is it missing `Content-Length`, missing `Content-Type`, or something else in llama.cpp's parser? Answer = add the diagnosis log (step 3) and paste the real 500 response body; if headers/length fix doesn't resolve, we may need a different change.
2. Should `Content-Length` be set only for POST (`stream`) or also affect GET models listing? Recommend: builder method used by both, but safe default applies to all.
