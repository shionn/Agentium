# Spec Delta

## Purpose

Lets users run a local, agentique AI assistant inside Eclipse — chat with locally-hosted `llama.cpp` models (OpenAI-compatible endpoint), with three Copilot-like modes (Ask / Plan / Agent) that differ by injected system prompt and available tools, context preserved across model/mode switches via a client-side history buffer, multi-project skill discovery, and global convention injection.

## ADDED Requirements

### Requirement: Local LLM client
The system SHALL provide a local AI client talking to an OpenAI-compatible endpoint (`/v1/chat/completions`) over HTTP with Bearer auth (user-supplied API key). The endpoint URL is configurable per project (not hard-coded); the runtime exposes multiple models dynamically via `/v1/models`. On every request, the system SHALL send its own conversation history buffer as the `messages` list.

#### Scenario: Successful chat completion
- **WHEN** the user sends a message with a valid model and API key configured
- **THEN** the system returns an assistant response streamed from the local endpoint

#### Scenario: Model switch preserves context
- **WHEN** the user changes the selected model mid-conversation, then continues chatting
- **THEN** prior messages are still sent (client-side buffer) so context is NOT reset by the switch

#### Scenario: Invalid or missing API key
- **WHEN** no API key is configured (or it is rejected)
- **THEN** chat input is disabled with a clear error, without crashing

### Requirement: Ask mode — read-only advice
In **Ask** mode the system SHALL inject a base system prompt WITHOUT an editing/developer role and SHALL NOT include any file-write tool (`create_file`, `insert_edit_into_file`) in the request. The agent answers questions/advice only and may use web search; it SHALL not edit or create files.

#### Scenario: Ask stays read-only
- **WHEN** the user asks a question in Ask mode
- **THEN** no file-editing tool is available to the model and the answer contains advice, not edits

### Requirement: Plan mode — persist plan, forbid editing
In **Plan** mode the system SHALL inject a planner/systematic-breakdown role prompt and NO file-write tools. The agent SHALL write its produced plan as an artifact at `.agents/plan/<name>/PLAN.md` (SKILL-like syntax) inside the workspace and answer; it SHALL NOT execute any editing tool or modify project files other than writing that single PLAN.md.

#### Scenario: Plan is persisted, not executed
- **WHEN** the user asks for a plan in Plan mode
- **THEN** a `PLAN.md` file appears under `.agents/plan/<name>/` and no source files are edited by the agent

### Requirement: Agent mode — editing tools enabled
In **Agent** mode the system SHALL inject an agent/developer role prompt AND include exactly the file-write tools (`create_file`, `insert_edit_into_file`) in the request, so the model can create/edit project files directly.

#### Scenario: Agent edits files
- **WHEN** the user asks a coding task in Agent mode
- **THEN** the requested files are created/edited by the agent using those tools

### Requirement: Shared context across modes and models
The system SHALL maintain one client-side history buffer shared by Ask / Plan / Agent (context survives model switches too). Messages produced in one mode remain visible when switching modes, except a Plan artifact lives on disk at `.agents/plan/<name>/PLAN.md`, not inside the conversation.

#### Scenario: Reusing a plan from another mode
--- WHEN ---
the user generates a plan in Plan mode, then continues chatting in Agent mode
--- THEN ---
prior messages are retained; the on-disk PLAN.md is NOT re-injected into the live conversation to prevent infinite planning loops

### Requirement: Manual context compression on demand
The system SHALL send the full history verbatim until it approaches ~200k tokens. A user button compresses the current conversation on demand; before that click, exact wording is preserved and no summarization occurs.

#### Scenario: Manual compression preserves precision
--- WHEN ---
the user clicks the compress button mid-conversation without enabling a long task
--- THEN ---
the history is summarized and sent as one compacted message; prior exact wording is preserved until then.

### Requirement: Automatic context compression for long tasks
The system SHALL keep sending full history verbatim below ~200k tokens. For a heavy task with auto-compression enabled, Agentium SHALL deterministically extract key decisions and remaining steps into a compacted window once the buffer exceeds ~200k tokens so multi-hour sessions can continue autonomously.

#### Scenario: Automatic compression resumes a long task
--- WHEN ---
the user launches a heavy multi-hour task with automatic compression enabled and the buffer exceeds ~200k tokens
--- THEN ---
Agentium deterministically extracts older messages into a compacted window, records remaining sub-steps in its internal work-tracker (reliability over speed: pattern-based extraction beats costly LLM summarization on llama.cpp), and continues without manual intervention.

### Requirement: Copilot-like chat interface
The system SHALL provide a single vertical panel holding the whole interaction, top to bottom: conversation thread; an input box directly below it; then a toolbar row of always-visible action buttons — new conversation, mode selector, model selector, context-compression button, configuration, history. Mode/model/compression controls are independent of the active mode.

#### Scenario: Controls stay visible across modes
--- WHEN ---
a user switches between Ask, Plan and Agent modes in that panel
--- THEN ---
the mode selector, model selector and compression button remain available (only the conversation behaviour changes).

### Requirement: Incremental streaming responses
The system SHALL request a streamed response when the local endpoint supports it (OpenAI `stream: true`) and SHALL render tokens incrementally into the green AI-response bubble as they arrive, instead of blocking until the full reply is received. Configurable timeout/retry/rate-limiting SHALL keep the client usable on a slow or saturated llama.cpp server.

#### Scenario: Tokens appear live
--- WHEN ---
a user asks a question and the local model streams its answer token by token
--- THEN ---
the green bubble fills in progressively as tokens arrive; the input box stays responsive instead of freezing until completion.

### Requirement: Colored chat bubbles with Markdown rendering
The system SHALL render each message in the conversation panel as an HTML block whose 4px tall left color bar is part of the same markup (float:left), followed by the converted content on the right. It SHALL support three kinds: blue for the user, gray for reasoning/thinking, and green for the AI response; Markdown SHALL be parsed to a light HTML subset with syntax highlighting including tables.

#### Scenario: Three colored bubbles
--- WHEN ---
a conversation mixes a user message, an AI reasoning step and an AI answer in that panel
--- THEN ---
the left bar is blue for the user line, gray while reasoning flows, and green on the final answer; Markdown tables render as HTML tables.

### Requirement: Multi-project skill discovery
The system SHALL discover `*.md` skills from all Eclipse projects currently open (fixed structure `.agents/skills/<name>/SKILL.md`). Discovery must include both the project under development and a configurable shared workspace project (default `ShionnAgent`), not only the file or project currently selected.

#### Scenario: Skills discovered across opened projects
--- WHEN ---
skills exist in multiple open Eclipse projects, including the configured shared one
--- THEN ---
they are surfaced as context regardless of which project is open

### Requirement: Global convention injection
The system SHALL inject `AGENTS.md` from both sources available — the project under development and the configured shared workspace (default `ShionnAgent`) when present — into every agent request, so all modes respect those conventions.

#### Scenario: Conventions applied in Agent mode
--- WHEN ---
an `AGENTS.md` exists for either source while a coding question is asked
--- THEN ---
the response reflects both sets of conventions (naming, structure, etc.)