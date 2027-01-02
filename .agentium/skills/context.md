---
name: context
description: Load a context file at the start of a conversation, keep it up to date as the single tracking file, and save progress back to it on demand
when: the user says "charge ce context" (or `/context load`) pointing at a context file, or says "enregistre ton context"
---

# Context skill

A **context file** is the single tracking file of the current conversation: intent,
decisions, progress, open points. It complements the TODO (which is project-wide);
the context file is conversation-scoped.

## Loading — « charge ce context » / `/context load`

When the user says « charge ce context » (or `/context load`) and points at a file:

1. Read the pointed file with `ReadFile` **before anything else**.
2. Treat it as the tracking file of this conversation: it holds the intent, the
   decisions taken, what has been done and what remains.
3. **Keep it up to date along the way** — when a decision is taken, a task is
   completed or a new open point appears, update the file (via `EditFile`, in the
   appropriate section) instead of only reporting it in chat.
4. Never invent content: only record what was actually discussed or done.

## Saving — « enregistre ton context » / `/context save`

When the user says « enregistre ton context » (or `/context save`) :

1. If a context file was loaded at the start of the conversation, save the
   information obtained since then (decisions, progress, open points) into that
   **same file** — do not create a new one.
2. If no context file was loaded, create a new file (suggest a path like
   `docs/context/<topic>.md` or ask the user), write the current state into it,
   and tell the user where it was saved.

## Rules

- The context file follows the same conventions as other docs in `docs/context/`
  (English, structured sections, journal of decisions).
- Do not let the context file drift from the TODO: project-wide state belongs to
  `TODO.md`, conversation-scoped state belongs to the context file.
- When loading, never overwrite the file — only read, then update surgically.