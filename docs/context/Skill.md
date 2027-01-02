# Context — Skills (reusable prompt instructions)

> Design & decision file for the « Gestion des SKILLS » ticket (`TODO.md` → ✨ Fonctionnalités).
> Captures the intent, the decisions taken, the spec, and the current implementation
> state. **The implementation is done by the user, in his own style** (personal project,
> done for pleasure in his free time) — this file records the decisions and the contract
> the implementation must respect.
>
> Related: `docs/context/Prompt.md` (unified system prompt architecture),
> `docs/context/TODO.md` (chantier SKILLS).

## 🎼 Background

Agentium already injects two kinds of prompt content:

- **Global, per mode** — `META-INF/<mode>.user.prompt.md` (unified system prompt,
  one file per mode, injected for every session).
- **Project-scoped** — `/{PROJECT}/.agentium/AGENTS.md` (conventions, build commands,
  preferences; injected via `{AGENT_MD_CONTENT}` when a project is selected).

**Skills** are the missing third kind: *small, reusable instruction blocks loaded on
demand* (e.g. « commit message style », « how to run a Jira workflow »). They are
discovered by the LLM from an always-injected index, and loaded by the LLM itself
(read like any other file) when the user's request matches.

## 🛠️ Working method for this chantier

1. **Specify first, code second** — this file is the single source of truth;
   decided items are marked `[x] decided`, open items `[ ] open`. Nothing gets
   implemented before the remaining open questions are closed.
2. Once decided, the outcome is transcribed into `TODO.md` (journal « ✅ Résolu »)
   like the other chantiers (Conductor, History, RunTests).
3. Implementation, when it starts, follows existing patterns:
   - reading files → `PromptReader` style;
   - prompt injection → same envelope mechanism as the `AGENTS.md` attachment;
   - convention test → `ModeTest`-style when a naming contract is introduced.
4. Small increments only: each step must leave the plugin working.

## ✅ Decisions taken

| Topic | Decision | Rationale |
|---|---|---|
| Location | **`/{PROJECT}/.agentium/skills/<SKILL_NAME>.md`** (flat file, project-scoped only for now) | Same folder convention as `AGENTS.md` (`.agentium/`), versioned with the repo. User-global store (`Platform.getStateLocation`) **dropped for now** — YAGNI, add later only if a real cross-project need appears. |
| File vs folder | **Flat file `<SKILL_NAME>.md`** | A folder (`<SKILL_NAME>/SKILL.md`) only makes sense when the skill embeds resources (scripts, templates) next to it. Two coexisting shapes would be **misleading for the LLM** (which path to use?). **Possibility noted for later**: if resource-bearing skills become a need, switch to the folder shape *in one go* (or define a single precedence rule), never mix both without a rule. |
| Format | **Markdown with front-matter** (`---` block: `name`, `description`, `when`) + body | Front-matter feeds the always-injected **index** (cheap, a few lines per skill); the **body** is injected on demand. Without front-matter the description would have to be derived from the body (first line? title?) — fragile. Parser: ~20 lines, no dependency (split on `---`, parse `key: value`). |
| Activation | **Agent-driven only** — the LLM matches the user request against the index (`description` / `when`) and loads the skill itself | The Jira example (user says « on commence le JIRA-1234 » → the LLM finds the `jira` skill and follows its instructions) needs **no UI and no dedicated tool**. UI menu and `UseSkill` tool were proposed then **dropped as over-engineering**: Copilot has no such menu; the LLM already has every tool it needs. |
| Loading mechanism | **No `UseSkill` tool** — the LLM reads `skills/<name>.md` with `ReadFile`, like any other file | The injected index gives name + description + path; `ReadFile` loads the body. Bonus: the body can reference other repo files that the LLM reads on its own. A dedicated tool would only add ceremony (one more tool to maintain). |
| Prompt injection | **`<skills>` index section in the prompt envelope**, same mechanism as the `AGENTS.md` attachment (`{AGENT_MD_CONTENT}`) | The index is always present (discoverability at near-zero token cost); bodies cost tokens only when used. Same reading/substitution path as `AGENTS.md` → no new plumbing concept. |
| Manual forcing | **`/<SKILL_NAME>` in the user message — deferred option** (not in the first increment) | If the user really wants to force a skill, they can say « utilise le skill X » in chat (the LLM loads it from the index). A `/skill` command is a nice later addition, not needed for the core loop. |
| First skill | **`context.md`** (`.agentium/skills/context.md`) — created as if the mechanism already existed | Formalizes the existing habit: « charge ce context » → load the pointed file as the conversation tracking file, keep it up to date; « enregistre ton context » → save into the loaded file (or create a new one). Proves the spec before any code. |
| Injection point | **`{SKILLS_INDEX}` placeholder in the 4 `META-INF/*.user.prompt.md`** (inside `<instructions>`, after the `AGENTS.md` attachment) | User prompt chosen over system prompt: same envelope as `{AGENT_MD_CONTENT}` (project-scoped content), system prompt stays stable. `<skills>` section wraps the placeholder. |

## 📋 Proposed spec (decided parts)

### Layout

```
/{PROJECT}/.agentium/
├── AGENTS.md
└── skills/
    ├── commit-style.md
    ├── jira.md
    └── ...
```

### Skill file format

```markdown
---
name: commit-style
description: How to write commit messages in this project
when: writing a commit message or reviewing git history
---

Instruction body (markdown, injected verbatim when the skill is loaded).
```

- `name` = file base name (naming contract, testable like `Mode` ↔ prompt file).
- `description` = one line, what the skill is for (index).
- `when` = when to use it (index; the matching signal for the LLM).
- Body = the instructions, injected verbatim when the skill is loaded.

### Runtime flow

1. At prompt build time, the store scans `/{PROJECT}/.agentium/skills/*.md`,
   parses the front-matter, and builds the **index** (name + description + when).
2. The index is injected in the prompt envelope (section `<skills>`), like
   `{AGENT_MD_CONTENT}`.
3. The user asks something; the LLM matches against the index; when a skill
   matches, it calls `ReadFile` on the skill file and follows its instructions.
4. No session state, no activation flag: each turn, the LLM decides from the
   index what to load. (If a skill must stay "active" for several turns, the
   index entry is enough — the LLM can re-read the file.)

## 🔍 Open questions (before implementation)

| Question | Options | Status |
|---|---|---|
| Index injection point | `{SKILLS_INDEX}` in the 4 user prompts | `[x] decided` — user prompt (see decisions table) |
| Scan scope | flat `skills/*.md` only | `[x] decided` — flat only (consistent with the flat-file decision) |
| Missing/invalid front-matter | log + skip, « (no description) » fallback | `[x] decided` — log + skip, entry still listed with « (no description) » |
| Skill naming contract test | test verifying `name` == file base name, like `ModeTest` | `[ ] open` — suggest yes, cheap |
| `/​<SKILL_NAME>` command | syntax, parsing point, interaction with the index | `[ ] open` — deferred, out of first increment |
| User-global skills | `Platform.getStateLocation(bundle)/skills/`? | `[x] decided` — dropped for now, reopen only on real need |

## 🚧 Implementation state (coded by the user)

> **Working method for the code part: the user codes himself** — personal project done
> for pleasure in his free time. The AI must NOT write or rewrite source files of this
> chantier; it specifies, reviews on request, and updates the docs (this file, `TODO.md`).
> The agent's earlier skeleton was **deleted by the user on purpose** — nothing of it remains.

Current state of the working tree:

| Piece | State |
|---|---|
| `.agentium/skills/context.md` | **Done** — first skill, created per spec (front-matter + body). |
| `{SKILLS_INDEX}` placeholder in the 4 `META-INF/*.user.prompt.md` | **Done** — `<skills>` section inside `<instructions>`; the substitution side is not implemented yet, so the placeholder is currently injected **verbatim** (harmless, disappears once the code lands). |
| Skills scan + front-matter parse (new class, e.g. `SkillIndexReader`) | **To do** — entirely up to the user, from scratch. |
| `{SKILLS_INDEX}` substitution in `PromptReader#readRaw` | **To do** — the user's own implementation, next to the `{AGENT_MD_CONTENT}` case. |

### Contract the implementation must respect (decided above)

- Scan `/{PROJECT}/.agentium/skills/`, flat `*.md` only.
- Parse the front-matter (`---` block); on missing/invalid front-matter: log + skip
  (or list with « (no description) »), never crash the prompt build.
- The index only carries `name` + `description` (+ `when` if useful) — **the bodies
  are never injected by the code**, the LLM loads them with `ReadFile`.
- Guard `Context#getProjectName() == null` and missing folder → empty index
  (the placeholder must still resolve, prompt build must not fail).
- Error handling style: `Platform.getLog(...)` inline, like `PromptReader` (no logger field).

Remaining steps:

1. Implement the scan + substitution (user).
2. Convention test (`name` == file base name) — if decided.
3. Validate in real conditions: open a session, check the `<skills>` section in the
   prompt, ask « charge ce context » and verify the LLM loads `context.md` from the
   index (the Jira-style flow).

## ✅ Decisions journal

- Specification session (all `[x]` decisions above): flat file, project-only, front-matter,
  agent-driven activation, no `UseSkill`, no UI, user-prompt injection, `/skill` deferred.
- First skill `context.md` created as dogfooding of the « charge ce context » workflow.
- **Code ownership: the user implements everything himself** (agent skeleton deleted on
  purpose; AI = spec/review/docs only).

*(transcribed into `TODO.md` « ✅ Résolu » when the chantier is fully delivered and validated)*
