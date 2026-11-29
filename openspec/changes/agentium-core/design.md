# Design

## Context

See proposal.md - Why. Greenfield Eclipse extension (package `agentium.core.*`, pure Eclipse PDE build in `/home/shionn/projects/AI/Agentium`, Java 25 — no Maven/Tycho). The AI backend is local `llama.cpp` (`llama-serve`) on a configurable OpenAI-compatible endpoint — not cloud Copilot and not the Azure-linked BYOK of microsoft/copilot-for-eclipse.

## Goals / Non-Goals

**Goals:**
- Three Copilot-like modes (Ask / Plan / Agent) differing by injected system prompt AND available tools, exactly as `BuiltInChatMode.java` defines: Ask = Q&A without tool config; Agent = file/command tools active; Plan = planning UI but no tool config.
- Context preserved across model/mode switches via a client-side history buffer (not server-dependent).
- Multi-project skill discovery + global convention injection into every request.

**Non-Goals:**
- Replacing Eclipse's built-in assistants or overriding E4 — add a side-by-side panel only.
- Cloud AI providers; local endpoints only (configurable, currently `llama.cpp`).
- Full LSP integration / language-server protocol implementation.
- **Durable disk persistence of the conversation history across Eclipse restarts** — treated as nice-to-have (buffer in-memory for now); a skill-based context workaround exists but is imperfect.

## Decisions

### D1 — Build custom vs fork copilot-for-eclipse
**Decision:** Build Agentium from scratch as a pure Eclipse PDE plugin (package `agentium.core.*`, no Maven/Tycho).
**Why:** microsoft/copilot-for-eclipse delegates to a *language server* and its auth is locked to GitHub Copilot / Microsoft; the BYOK LSP package is Azure-linked, so it cannot be repointed at a free OpenAI-compatible endpoint. Forking would fight a closed architecture (last release needs Eclipse 4.38 + Java 21).

### D2 — AI client
**Decision:** A thin `LLMClient` wrapping an HTTP POST to `/v1/chat/completions` with Bearer auth, OpenAI request/response shape; runtime model list from `/v1/models`. The endpoint URL is configurable per project.
**Why:** minimal surface, easy to test and mock. Because there is no external LSP (unlike Copilot), Agentium assembles the full `messages` array itself — system prompt + history — which keeps all mode/tool logic in one place (`LLMClient`).

### D3 — Modes = state + per-mode request assembly
**Decision:** A simple enum of modes (Ask / Plan / Agent). On every request, build `messages = [systemPrompt(mode), ...historyBuffer]` and a tool whitelist depending on the mode: **NONE** for Ask/Plan; exactly `{create_file, insert_edit_into_file}` for Agent. No file-write tool is ever sent in Ask or Plan (read-only behaviour enforced at the client).
**Why:** mirrors `BuiltInChatMode.allowsToolConfiguration()` semantics but implemented locally — no backend to hide it behind.

### D4 — Skill discovery scope
**Decision:** Scan only Eclipse projects that are currently open, using a fixed structure `.agents/skills/<name>/SKILL.md`. Include both the project under development and a configurable shared workspace project (default `ShionnAgent`).
**Why:** AI Peon was project-scoped; users want cross-project conventions visible everywhere. Scanning only *open* projects avoids scanning the whole disk (cost/latence).

### D5 — Client-side history buffer for context across model switches
**Decision:** Maintain an in-memory `List<ChatMessage>` in the session controller, sent as `messages` on every request; persisting it to disk across restarts is deferred. Changing the selected model keeps the same buffer (metadata change only).
**Why:** Confirmed that switching model resets server context — so we must not rely on the server. In-memory is sufficient for a single Eclipse session; durability is out of scope now.

## Risks / Trade-offs

- [llama.cpp endpoint latency] → Mitigation: buffer + configurable URL keep it decoupled; Phase 0 connectivity check before coding.
- [Plan artifact vs live conversation loop] → Mitigation: PLAN.md lives on disk, NOT in the history buffer (Requirement on shared context forbids re-injecting it), breaking the planning loop.
- [Lombok `@Data` setter chaining pitfall] → Mitigation: follow project convention (no chained setters); AssertJ with `.as(...)` in tests.
- [In-memory history lost on Eclipse restart] → Mitigation: accepted for now; a skill-based context workaround exists but is imperfect (Non-Goal).

## Migration Plan

_(Greenfield — no rollback needed.)_ Steps: confirm existing PDE structure (`.project` PluginNature + `build.properties`) compiles clean → LLM client + model selector + buffer → per-mode system prompt/tool whitelist → shared context across modes → multi-project skills discovery → AGENTS.md injection → SWT/E4 sidebar UI → tests/polish. Artifacts persist as versioned specs under `openspec/specs/`.

## Open Questions

- **JDK target:** project currently set to Java 25 — verify bundle/SWT compatibility with Eclipse (Copilot-for-Eclipse recommends 21). Resolve before packaging if it surfaces.


### D6 — Context compression by threshold (~200k tokens)
**Decision:** The client-side history buffer grows freely (no hard cap below a threshold). When the serialized buffer approaches ~200k tokens, Agentium SHALL trigger context compression: summarize older messages and/or transfer essential information into a fresh compacted window to keep a safety margin (~20% headroom), preserving semantic content. Below that threshold the full history is sent verbatim (server supports 256k tokens at ~40 tok/s).
**Why:** Confirmed by shionn — server handles up to 256k tokens without major slowdown, but a margin switch around 200k avoids latency spikes and token overflow.

### D10 — OpenSpec `tasks.md` is separate from Plan-mode output

### D11 — Light Plan.md template (conversational breakdown)
**Decision:** A Plan produced in Plan mode follows a light, SKILL-like structure: one-line goal; an ordered list of steps with checkboxes (`- [ ]`/`- [x]`) so the user can track progress and resume after interruption; acceptance criteria per step; current status. No heavy artifact/index — it lives inside the shared buffer (and optionally as a `.agents/plan/<name>/PLAN.md` snapshot).
**Why:** shionn wants resumable tracking for long work, but Plan mode stays lightweight/conversational by design (D10) — no index/suivi system.

### D12 — Copilot-like chat interface
**Decision:** A single vertical panel with this top-to-bottom layout: conversation thread on top; an input box directly below it; then a toolbar row of action buttons — new conversation, mode selector, model selector, context-compression button, configuration, history. Mode/model/compression controls are always visible (independent of the active mode).
**Why:** shionn wants the exact Copilot experience — one big window holding conversation + input + control bar; nothing else.

### D16 — Incremental streaming (SSE) rendering
**Decision:** `LLMClient` SHALL request streaming when the endpoint supports it (`stream: true`). Tokens are appended to the green AI-response bubble incrementally as they arrive, not blocked until completion. Configurable timeout/retry/rate-limiting handle slow or saturated llama.cpp servers gracefully.
**Why:** shionn chose incremental streaming (option a) over waiting for full responses — on a slow local model this keeps the UI responsive and shows the reasoning flow live instead of freezing the input box for 30s+.

### D13 — Chat rendering: HTML bubbles with colored left bar and Markdown coloration
**Decision:** Messages render as an HTML block where a 4px tall colored left bar (`<div style="float:left;width:4px;background:<color>">`) is part of the same markup, followed by Markdown-converted content on the right column. No dedicated Swing component for the bar — alignment is guaranteed by shared HTML layout.
**Why:** shionn confirmed (grilling) three message types with a left color bar; doing it in pure Swing risks vertical misalignment between an independent panel and the text pane, while embedding the bar in the HTML keeps them perfectly aligned on every line for free.

### D14 — Message type palette
**Decision:** Three rendered message kinds: **blue = user (human)**, **gray = reasoning/thinking**, **green = AI response**. Markdown is parsed to a light HTML subset (`<b>`, `<code>`, inline code, tables) and colorized per kind; the "thinking" stream is shown as gray flowing text like Copilot.
**Why:** shionn's confirmed layout — one vertical panel (conversation on top, input below, toolbar row of always-visible buttons), with these three colors distinguishing who/what speaks.
**Decision:** The change's `tasks.md` (OpenSpec artifacts, in `openspec/changes/agentium-core/tasks.md`) describes how to *build Agentium itself*. It uses checkbox tasks (`- [ ]`, `- [x]`) for the implementation phases. This stays independent of Plan mode: Plan mode produces only a conversational plan inside the shared buffer (no heavy disk artifact, no index). For large multi-phase work the user tracks progress with OpenSpec `tasks.md`; Plan mode remains lightweight and ephemeral by design.
**Why:** Avoids two sources of truth for "what to do". OpenSpec tasks own long/hard work; Plan mode stays a quick conversational breakdown within one session.
**Decision:** Use the same JDK as the targeted Eclipse version (currently Eclipse 2026-09, which runs on JDK 25). Do NOT pin to an older JDK for bundle compatibility unless packaging surfaces a conflict; keep Java 25.
**Why:** shionn targets current Eclipse (2026-09) and its runtime is JDK 25; recent llama.cpp runtimes also expect modern Java. Only downgrade if SWT/E4 bundles fail to build on 25.

### Open Questions / Future work — web search (NOT core)
**Decision:** Web search is explicitly **out of scope for the initial release**. Ask mode answers questions/advice only, no live web fetching. If needed later it SHALL be added as an external tool integration (e.g. a Selenium server or JavaFX-based browser automation), not built into `LLMClient`. This keeps core Agentium dependency-free and testable.
**Why:** shionn confirmed he will add the search capability with an external tool/Selenium later, so it must not block the initial build nor be promised as a hard requirement.

### D8 — Two context-compression modes
**Decision:** The client-side history buffer supports two compression triggers:
- **Manual mode**: a user button compresses the current conversation on demand (classic behaviour; keeps full precision until clicked).
- **Automatic mode**: when the user launches a long task, Agentium enables automatic compression — it SHALL summarize/transfer essential information into a compacted window as the buffer grows past ~200k tokens, so multi-hour sessions can continue without manual intervention. Enabling auto-compression implies the agent maintains an internal work-tracker (see D9) to resume after each compression.
**Why:** shionn wants both — lightweight on-demand control for normal use, and autonomous context management for heavy tasks (e.g. 10h sessions). Reliability over speed: prefer deterministic pattern-based extraction of key decisions/steps over costly LLM self-summarization (which can hallucinate and is slower on llama.cpp).

### D9 — Internal work tracker enabled by auto-compression
**Decision:** Under automatic compression only, Agentium SHALL keep a lightweight internal record of in-progress sub-steps so that after each summary it knows what remains to resume the task. This tracker is NOT persisted across Eclipse restarts (nice-to-have) and lives inside the conversation buffer; it exists solely to make lossy summarization safe for long tasks.
**Why:** Automatic compression loses exact wording, so a minimal progress marker lets the agent continue rather than restarting from scratch.
