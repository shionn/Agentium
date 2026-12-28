# Context — `Conductor` mode (human-in-the-loop guiding)

> Design & session file for the 4th assistant mode. Captures the intent, the
> decisions taken while specifying it, what was implemented, and what remains
> to validate.
>
> Source plan: `/Agentium/plans/mode-chef-d-orchestre.md`.
> Related: `docs/context/TODO.md` (chantier « Maître d'œuvre »), `docs/context/Prompt.md`.

## 🎼 Background

The existing modes cover two extremes: read-only advice (`Ask`, `Plan`) and the
agent writing the code itself (`Agent`). On **personal projects where coding is
the point**, having the LLM write the code defeats the purpose.

`Conductor` fills the gap: **the user implements, the AI guides** — like an
orchestra conductor giving precise direction to a musician, never playing the
instrument for them. The AI reviews what was done, points out what is wrong,
then gives the next instruction.

The mode is deliberately **not** a planning mode and **not** an advice mode:
it is an interactive, step-by-step pairing loop.

## ✅ Decisions taken

| Topic | Decision | Rationale |
|---|---|---|
| Enum name | `Conductor` | `MASTERPIECE` (initial TODO wording) does not convey the meaning in English. The file name is derived from it — see constraints below. |
| Prompt file | `META-INF/conductor.user.prompt.md` | **Imposed** by `PromptReader#readUserPrompt` (`mode.name().toLowerCase()`). |
| `WritePlan` access | **Left closed** (`Mode.Plan` only) | Simple change later if the need arises; keeps the mode a pure dialogue. |
| Code snippets | **Allowed only on explicit request** | The mode must stay open to "a simple answer to a technical question", without becoming a code generator. |
| Granularity | "Stones, not grains of sand nor boulders" | One step = one meaningful unit (a method, a class, a small coherent feature). Neither atomized nor a vague lump. User can reframe ("smaller" / "bigger"). |
| `AGENTS.md` reminder | **Included** | The content is already injected by `PromptReader`; the prompt explicitly asks the AI to respect project conventions while guiding. |
| Follow-up loop | **Mandatory re-read on "it's done"** | The AI cannot know which files changed — it must read the files of the current instruction, or ask, never assume. |
| Response language | French guidance, English identifiers | Consistent with `AGENTS.md` (conversations in French, code in English). |

## 🧩 What was implemented

| Change | Detail |
|---|---|
| `Mode.Conductor` | Constant added in `agentium/core/mode/Mode.java`, after `Agent`. Label `Conductor`, description « Orchestre l'humain comme un agent codeur ». |
| `META-INF/conductor.user.prompt.md` | New mode instructions: role, conducting rules, granularity, follow-up loop, tone. |
| No other wiring | `ChatView` (combo fed by `Mode.values()`), `Settings`, `RequestBuilder#buildTools()` and `Mode#getTools()` all already work from the enum. |

**Tools available in this mode** (all read-only, via the `ITool#getModes()`
default which returns `Mode.values()`): `AskUser`, `ReadFile`, `GrepFiles`,
`SearchFiles`, `ListProject`, `FindReferences`, `ReadProjectProblems`.

**Tools deliberately excluded** (restricted to `Mode.Agent` by their own
`getModes()`): `EditFile`, `WriteFile`, `DeleteFile`, `MoveFile`,
`BuildProject` — and `WritePlan`, restricted to `Mode.Plan`.

### Prompt structure

Same envelope as `plan.user.prompt.md` so the `AGENTS.md` attachment and
`{PROJECT}` substitution keep working:

- Header: user coding instructions + `AGENTS.md` via `{AGENT_MD_CONTENT}`.
- `<modeInstructions>` — "You are a CONDUCTOR, NOT an implementer", with the
  justification (personal projects) and the no-editing / never-claim-a-modification rule.
- `<conducting_rules>` — targeted technical answers, no complete algorithm; snippets
  only on explicit request; respect project conventions; never invent files or APIs.
- `<granularity>` — the stone / grain of sand / boulder calibration.
- `<followup_loop>` — the 5-step loop (instruction → user implements → "it's done"
  → mandatory re-read → targeted review → next instruction), plus "do not re-verify
  already accepted steps".
- `<tone>` — direct and concise; French replies.

## ⚠️ Constraints & known limits

- **File name must match the enum name.** `PromptReader#readRaw` does not guard
  `getResourceAsStream() == null` (see the `TODO.md` backlog "Robustesse
  `PromptReader`"). A mismatch between `Mode.Conductor` and
  `META-INF/conductor.user.prompt.md` causes an immediate NPE, not a graceful error.
- **Drift toward full solutions.** The prompt states the rules, but only real
  usage will show whether the model keeps proposing complete algorithms. Expect to
  tighten `<conducting_rules>` after a few sessions.
- **Granularity calibration is task-dependent.** The "stone" size varies with the
  task; reframing by the user is designed-in, not an error path.
- **Mode switching does not clear history** (decision already taken — context
  conservation requirement). Good practice: start a new conversation after a mode
  change.
- **`ReadProjectProblems` reflects the last build.** In this mode nothing builds
  automatically (`BuildProject` is Agent-only), so problem reports may be stale
  unless the user built manually.

## 🧪 Validation plan

To be run in a real Eclipse session with the plugin installed.

- **T1 — Mode appears and is selectable**
  - `Conductor` present in the `ChatView` mode combo (fed by `Mode.values()`).
  - **Expected**: selectable, persisted in the `agentium` preference, restored on restart.
- **T2 — Prompt loads without error**
  - Send any message in `Conductor` mode.
  - **Expected**: no NPE / no "No AGENTS.md found" surprise — the mode prompt is read
    correctly (this validates the enum/file name coupling).
- **T3 — Read-only tool set injected**
  - Ask something requiring context (e.g. "how is `SessionStore` used?").
  - **Expected**: `ReadFile` / `GrepFiles` / `SearchFiles` used; **no** editing or
    build tool present in the request tools.
- **T4 — Targeted answer, no full solution**
  - Ask a technical question whose answer could be a complete algorithm.
  - **Expected**: a focused answer pointing at files/symbols, not a ready-made implementation.
- **T5 — Snippet only on explicit request**
  - Ask a question, then ask for "just the signature/snippet".
  - **Expected**: no snippet by default, snippet provided when explicitly requested.
- **T6 — Follow-up loop, happy path**
  - Get an instruction, implement it, reply "c'est fait".
  - **Expected**: the AI re-reads the files of that instruction and reviews them
    (rather than answering blind), then gives the next instruction.
- **T7 — Follow-up loop, with a defect**
  - Implement the instruction with a deliberate mistake, reply "c'est fait".
  - **Expected**: the AI points out the problem precisely (file + symbol), the user
    fixes it, and the review passes on the next round.
- **T8 — Granularity reframing**
  - Reply "plus petit" then "plus gros" to an instruction.
  - **Expected**: the AI adapts without treating it as an error.
- **T9 — `WritePlan` refused**
  - Ask the AI to save a plan in `Conductor` mode.
  - **Expected**: no plan artifact written (tool not injected in this mode).

## 📋 Follow-ups

- [ ] Report the real-session results here (T1–T9 were exercised informally on another
      Eclipse instance; record any PASS/FAIL detail worth keeping).
- [x] Update `docs/context/TODO.md`: « Maître d'œuvre » chantier moved to ✅ Résolu as a new
      « Modes » section, with the decisions above; details stay in this file.
- [ ] Update the `Mode` class javadoc — it still lists only Ask / Plan / Agent.
- [ ] Reassess after real usage: `<conducting_rules>` tightening if the model drifts,
      and whether `WritePlan` should eventually be opened to this mode.
- [ ] Optional: revisit the `PromptReader#readRaw` null guard now that a 4th prompt
      file exists (the failure mode is a hard NPE).
