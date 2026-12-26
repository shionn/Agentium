# History — Session context (chat history persistence feature)

> Working context snapshot, to be reloaded at the start of a session when resuming work.
> Related files: `docs/context/TODO.md`, `plans/historique-sessions-combo-box.md`.
> Last update: after real-environment validation of session save/load (first tests OK).

## Feature: session persistence with history Combo

Persist the chat history to JSON files (one file per session, in
`Platform.getStateLocation(bundle)/sessions/` = `<workspace>/.metadata/.plugins/Agentium/sessions/`)
and reload sessions through a `Combo` in the `ChatView` toolbar. Saving happens at the end of
each generation (server `DONE`), not on the Stop button.

## Decisions taken

- **Storage**: standard Eclipse bundle state location via
  `Platform.getStateLocation(FrameworkUtil.getBundle(...)).append("sessions")`.
  Global per workspace, multi-project, no `ResourcesPlugin` traversal, no purge (user cleans manually).
- **Save trigger**: end of generation (`DONE`), in `ChatService#chat` when no tool call follows.
- **Title**: first user message, last `Content` text, truncated to 50 chars (`Math.min` guard),
  prefixed with `dd/MM HH:mm — ` from `updateDate`. Date kept OUT of the stored title (UI composes it).
- **Reasoning**: NOT resent to the server (standard practice; token cost). `Session#addToHistory`
  skips `REASONING` — handled in `ResponseBuilder#onSse`.
- **`Content` merge**: `TextContent` and `Content` merged into one concrete class with a builder
  (`Content.builder().text(...).build()`). Kills the Gson abstract-class deserialization bug
  without needing a `TypeAdapter`. Wire format unchanged (`{"type":"text","text":"..."}`).
- **History UI**: `Combo` in `buttonsPane`; `getMenu()`/`MenuListener` abandoned (Combo dropdown is
  not a `Menu` widget, no "dropdown opened" event). Refresh strategy: re-populate at deterministic
  moments (init, after generation, after new session).

## Done / validated

- `Session` (history, createDate, updateDate, project, `getDisplayName`).
- `SessionStore` (init loads `.json` files, `createNewSession`, `getCurrentSession`,
  `listLastSession`, `saveCurrentSession` with null guard + `folder.exists()` guard, `load`).
- `ChatService` wired to `SessionStore` (chat, callTool, clearHistory → newSession, loadSession).
- `RequestBuilder` builds requests from `session.messages()`.
- `ChatView`: history Combo + selection → `loadSession` + `conversation.replay(...)`.
- **Real-environment tests OK**: session saves at end of generation, reloads correctly, context preserved.

## Remaining / known issues

- [ ] **Tests do not compile**: `RequestTest` and `LlmClientStreamTest` still reference the removed
      `Content.TextContent` — migrate to `Content.builder().text(...).build()` and drop the imports.
- [ ] **`TreeSet` latent bug in `SessionStore`**: comparator on `updateDate` only →
      (a) two sessions in the same millisecond are silently dropped as duplicates;
      (b) order goes stale when `updateDate` changes after insertion.
      Fix: `ArrayList` + sort in `listLastSession`
      (`Comparator.comparing(Session::getUpdateDate).reversed()`).
- [ ] `StandardOpenOption.CREATE` without `TRUNCATE_EXISTING` in `saveCurrentSession` —
      safe today (history only grows) but fragile.
- [ ] History Combo refresh moments (init / after generation / after new session) to finalize.
- [ ] `SessionStore#load` does not call `requestBuilder.clear()` — verify `previousProject`/`previousFile`
      behavior after switching sessions (context prefix may not be re-injected).

## Next candidates

- Wire the "Compresser" button (see TODO.md « Fonctionnalités »).
- `ReadProjectProblems` tool (TODO.md backlog).
- Session rename in the history UI (double-click / context menu) — deferred by design.