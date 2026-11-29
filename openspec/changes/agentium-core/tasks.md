# Tasks

## 1. Setup

- [x] 1.1 Confirm the local endpoint is reachable from this host with Bearer auth (`curl -s http://llama:8080/v1/models -H "Authorization: Bearer <CLÉ_API>"`) and record exposed models — verified working, blocks further work
- [ ] 1.2 Confirm the project builds clean under Eclipse PDE (build.properties → bin/, no Maven/pom.xml) in package `agentium.core.*` with HTTP client (`java.net.http.HttpClient`) + minimal JSON parser; verify a chat round-trips against the local endpoint and that compilation succeeds without any external build tool
- [x] 1.3 Respect the code conventions from ShionnAgent/AGENTS.md throughout implementation: SRP, no unjustified static, tabs-only indentation, KISS, no Python; for Java use explicit setters (no Lombok @Data ni chaînage). NOTE : la partie style de tests (CamelCase public `test*` + AssertJ `.as("reason")`, Mockito/@InjectMock) est en stand-by (§8.1/§8.2 à activer plus tard — aucun test unitaire écrit pour l'instant). Verify the active conventions are followed before coding.

## 2. Core Implementation

- [x] 2.1 Implement `LLMClient`: POST `/v1/chat/completions` Bearer auth, OpenAI request/response shape, configurable endpoint URL from config; verify a chat round-trips against the local endpoint
- [ ] 2.2 Populate and expose the model list (`/v1/models`) in an independent combo box; verify switching models mid-conversation still sends prior messages (client-side buffer)
- [ ] 2.3 Implement context compression: a manual button AND an automatic trigger at ~200k tokens that summarizes older messages into a compacted window; keep an internal work-tracker of in-progress sub-steps so the agent resumes after each summary; verify both modes preserve resumable state


## 3. Per-Mode Request Assembly

- [x] 3.1 Implement a session history buffer (`List<ChatMessage>`) shared by all modes and prepended to every request as `messages`; verify context survives Ask→Plan→Agent switches
- [x] 3.2 Build the per-mode system prompt + tool whitelist: **NONE** for Ask/Plan, exactly `{create_file, insert_edit_into_file}` for Agent; verify a file-write model is absent from Ask and Plan requests but present in Agent


## 4. Modes Behaviour

- [ ] 4.1 Ask mode: inject base role (no editing), no write tools; verify the agent answers advice only and never edits files
- [ ] 4.2 Plan mode: inject planner breakdown role (light SKILL-like template: goal + ordered steps with checkboxes + acceptance criteria), no write tools; verify the plan appears in the shared buffer and NO source file is edited by the agent
- [ ] 4.3 Agent mode: inject developer role + edit tools; verify requested files are created/edited directly

## 5. Shared Context Across Modes

- [x] 5.1 Keep one working state across Ask/Plan/Agent (prior messages retained when switching); verify history is NOT lost
- [ ] 5.2 Keep the plan inside the shared buffer (optionally a light read-only snapshot); verify Agent mode does NOT re-inject that plan into the live conversation to prevent infinite planning loops

## 6. Skills & Conventions

- [ ] 6.1 Discover `*.md` skills from all *open* Eclipse projects using `.agents/skills/<name>/SKILL.md`; include a configurable shared project (default `ShionnAgent`); verify cross-project skills surface regardless of active project
- [ ] 6.2 Inject `AGENTS.md` from both sources — project under development and configured shared workspace when present; verify coding answers respect both sets of conventions

## 6b. Chat Interface Layout

- [ ] 6b.1 Build the single vertical panel with conversation thread on top, input box below it (SWT composite)
- [ ] 6b.2 Add the toolbar row of always-visible buttons: new conversation, mode selector, model selector, context-compression button, configuration, history; verify controls stay visible across Ask/Plan/Agent switches
- [ ] 6b.3 Render messages as HTML bubbles with a 4px left color bar (blue=user, gray=reasoning, green=Ai response) and Markdown syntax highlighting including tables

## 7. UI Sidebar SWT/E4

- [ ] 7.1 Build the sidebar panel with Ask/Plan/Agent mode switches, model combo box, skill/convention context view using SWT/E4
- [ ] 7.2 Wire each mode to its backend (Ask read-only; Plan artifacts only; Agent edit/code) and verify end-to-end for all three modes

## 8. Integration & Polish

- [ ] 8.1 Add AssertJ tests with `.as(...)` messages, public test classes/methods in CamelCase covering Ask/Plan/Agent flows + model switching
- [ ] 8.2 Run the full build + test suite; verify all green before archiving this change
