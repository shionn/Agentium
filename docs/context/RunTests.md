# Context — `RunTests` tool

> Design & session file for the `RunTests` tool. Captures the intent, the
> decisions taken while implementing it, what was implemented, the lessons
> learned along the way, and the test plan to validate.
>
> Related: `docs/context/TODO.md` (ticket `RunTests`), `plans/runtests-tool.md`.

## 📦 Background

The agent loop was: edit → `BuildProject` → `ReadProjectProblems` (markers of the
last build). But nothing could **execute the tests** or report test results — the
verification loop was incomplete. `RunTests` closes the gap: run the JUnit tests
of a project (or a single test class) and return a compact verdict.

Implemented in **Agent + Conductor + Ask** modes (Ask inclusion was a deliberate
user choice, even though it breaks the "Ask = read-only" principle — the tool is
non-editing, it only executes).

## ✅ What was implemented

| Change | Detail |
|---|---|
| `MANIFEST.MF` | `Require-Bundle`: `org.eclipse.debug.core`, `org.eclipse.jdt.junit.core`, `org.eclipse.jdt.launching`. |
| `TestRunner` (`core/tool/test/`) | Launches JUnit tests via `ILaunchManager` + `ILaunchConfiguration` of type `org.eclipse.jdt.junit.launchconfig`, waits via `CountDownLatch` + `TestRunListener#sessionFinished`, returns a `TestResults` record. |
| `TestResults` (`core/tool/test/`) | `record TestResults(int testCount, List<ITestCaseElement> failures, List<ITestCaseElement> skippeds)`. |
| `TestResultFormatter` (`core/tool/test/`) | Verdict line + `[FAIL] Class#method` + first 5 trace lines per failure + `N more failures not shown` (cap 100). `No tests found in project 'X'.` when `testCount == 0`. |
| `RunTestsTool` (`core/tool/`) | Parameters: `project` (required), `testClass` (optional, fully qualified name). `getModes()` → Agent, Ask, Conductor. |
| `ParameterReader#retrieveTestClass` | Resolves the optional `testClass` parameter to an `IType` (via `JdtFinder#retreiveType`). |
| Enum `Tool` | `RunTests(new RunTestsTool())` declared (replaces the `// RunTests()` comment). |

## ✅ Decisions taken

| Topic | Decision | Rationale |
|---|---|---|
| Launch type | `org.eclipse.jdt.junit.launchconfig` | The initial guess `org.eclipse.pde.ui.JunitLaunchConfig` is the PDE/OSGi type — not available outside a plugin test environment. Verified empirically via a generated `.launch` file. |
| Configuration creation | Fresh working copy per run (`type.newInstance(null, name)`) | Reusing existing saved configurations is fragile (depends on user's Run Configurations). A non-saved working copy pollutes nothing. |
| Waiting strategy | `CountDownLatch` + `sessionFinished` | `ILaunch` has **no `join()` method** (the initial assumption was wrong). A polling loop (`sleep` + `AtomicBoolean`) was rejected. The JUnit session listener is the most precise end-of-run signal. |
| Test scope | Whole project (`testClass == null`) or a single class | Package-level scope rejected (low value, extra LLM error surface). Future evolution: `testClass#method`. |
| `CONTAINER` value | `"=" + project.getElementName()` | Validated by empirical test: `=Agentium` works, contrary to the `=Agentium/src/test` value found in the Eclipse-generated `.launch` file. **Test beats deduction.** |
| `TEST_KIND` detection | Regex on resolved classpath segments (`junit-jupiter-api[-_](\d+)`) + `findType` fallback | The loader must match the project's actual JUnit version (junit5/junit6). `findType` alone is **ambiguous in plugin projects**: required bundles embed JUnit 3/4/5 runtimes. |
| Result state reset | `reset()` at each run (counters + lists + **new latch**) | A reused `CountDownLatch(1)` field stays at 0 after the first run → second run returns instantly with empty results. Classic silent bug. |
| Response format | Verdict + `[FAIL]` + 5 trace lines + truncation | Mirrors `BuildProjectTool` / `MarkerFormatter` conventions. Traces truncated to 5 lines (the LLM needs the cause, not 40 frames); `ITestResult` exposes only the trace (no separate failed message). |
| `configuration.delete()` in `finally` | Kept | User tested: no exception raised on a non-saved working copy. |

## ⚠️ Constraints & known limits

- **No launch-failure handling yet**: a compilation error or invalid config makes
  `run(...)` throw `CoreException`, which `ChatService#callTool` returns to the LLM
  as a bare tool message. Planned: catch it and append markers (`MarkerReader#findProblems`).
- **JUnit version detection** is regex-based on jar names; exotic setups (shaded jars,
  custom container versions) may fall through to the `findType` fallback, which is
  ambiguous in plugin projects.
- **Blocking execution**: the conversation freezes while tests run (accepted assumption).
- **`ToolTest#testToolRequiredParameters`** must stay green: `RunTestsTool#getParameters()`
  contains `project` (verified).

## 🧪 Test plan

Run each case in a real Eclipse session with the plugin installed. Report PASS/FAIL.

- **R1 — All tests, green project**
  - Ask the agent to run tests of `Agentium` (no `testClass`).
  - **Expected**: verdict `N run, 0 failure(s)`; no `[FAIL]` blocks.
- **R2 — Deliberate failure**
  - Break one test assertion, run tests again.
  - **Expected**: `[FAIL] Class#method` + first trace lines; verdict shows the failure count.
- **R3 — Single test class**
  - Run with `testClass=agentium.core.client.stream.SseParserTest`.
  - **Expected**: only that class's tests run; verdict counts match.
- **R4 — Unknown test class**
  - Run with a non-existent `testClass`.
  - **Expected**: `class ... not found` error from `JdtFinder`, no crash.
- **R5 — Project without tests**
  - Run tests on a project with no JUnit tests.
  - **Expected**: `No tests found in project 'X'.` — not a positive-looking verdict.
- **R6 — Validation via `Conductor` mode** (the real goal of this session)
  - In `Conductor` mode, ask the agent to implement the `RunTests` plan step by step.
  - **Expected**: the AI guides the implementation, then triggers the tool execution;
    the whole flow works end-to-end (this validates both the tool and the mode).

## 📋 Lessons learned

- `TimeUnit.MILLISECONDS.wait(100)` is **not** a sleep — `wait()` is an `Object`
  monitor method; it throws `IllegalMonitorStateException` outside a synchronized block.
- `ILaunch` exposes no `join()`; use a launch/session listener + latch.
- Eclipse-generated `.launch` files are the best source of truth for launch
  configuration attributes — more reliable than javadoc when sources are unavailable.
- In plugin projects, `findType` resolves against required bundles too → ambiguous
  for library detection; prefer classpath-segment analysis.
- A `CountDownLatch` field initialized once is dead after the first countdown —
  recreate it per run when the runner is reused.
- Attach sources when possible (`org.eclipse.jdt.junit.core` sources were eventually
  attached) — it settles API debates instantly.

## 📋 Follow-ups

- [ ] Report the real-session results here (R1–R6).
- [ ] Update `docs/context/TODO.md`: `RunTests` ticket moved to ✅ Résolu.
- [ ] Handle launch failure (compilation errors) with markers complement.
- [ ] Future evolution: `testClass#method` scope; package scope if ever needed.
- ~~`ReadConsoleLog`~~ — REJECTED: `RunTests` already covers the need (verdict + stack
  traces), `ReadProjectProblems` covers project issues, and no script-execution tool
  (bash-like) is planned.
