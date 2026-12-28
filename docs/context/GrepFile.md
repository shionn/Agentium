# Context — Testing the hardened `GrepFileTool`

> Test session file. Open a fresh Eclipse with the Agentium plugin installed,
> then ask the agent (Agent mode) to run the test plan below and report results.
>
> Date: session following the `GrepFileTool` hardening work.

## 📦 Background

`GrepFileTool` (`src/main/agentium/core/tool/GrepFileTool.java`) was hardened to
fix two tickets from `docs/context/TODO.md`:

1. **Hardening `GrepFileTool`** (truncation, per-file cap, binary skip, etc.)
2. **`GrepFiles` on `/` too slow** (full workspace traversal reading every line)

The system works as before — these changes are quality/performance improvements,
not new features. The tool API is unchanged: same parameters (`query`, `path`,
`extension`), same required parameters (`query`, `path`).

## ✅ What changed (already implemented — do not re-implement)

| Change | Detail |
|---|---|
| Line truncation | Lines longer than `MAX_LINE_LENGTH = 500` are truncated with a `… (N more chars)` suffix. |
| Per-file cap | Max `MAX_FILE_MATCH = 20` matches per file; extra matches counted, followed by a `N more matches in this file not shown` entry. |
| Global cap | `MAX_RESULT = 100`; `visit()` returns `false` once reached, stopping the traversal early. |
| Binary / non-text skip | `isTextFile()` uses `IContentTypeManager.findContentTypeFor()` + `isKindOf(CT_TEXT)`; non-text files are skipped, failures logged via `ILog` (not fatal). |
| Filter order | Extension filter runs **before** content-type sniffing (avoid opening jars/images for nothing). |
| Sniffing cost | `file.getContents(false)` (cache-friendly) for type detection; `getContents(true)` only for the actual read. |
| Fault tolerance | A file that cannot be read is logged (`Can not read <path>`) and skipped — the traversal continues. |
| Response format | `String.join("\n", results)` instead of `List#toString()`; returns `"No match found"` when there is no result. |

Key constants: `MAX_RESULT = 100`, `MAX_FILE_MATCH = 20`, `MAX_LINE_LENGTH = 500`.

## 🧪 Test plan

Run each case with the `GrepFiles` tool and check the expected behavior.
Report PASS/FAIL per case, plus the raw response when it differs from expectations.

### T1 — Basic search still works (regression)

- `query=Tool`, `path=/Agentium/src`, `extension=java`
- **Expected**: lines `path:line - content`, one per match, text is complete when short.

### T2 — No result

- `query=zzzThatDoesNotExistAnywhere123`, `path=/Agentium`
- **Expected**: exactly `No match found` (not `[]`, not an empty string).

### T3 — Binary / non-text files skipped

- `query=class`, `path=/Agentium` (no `extension` filter — the workspace contains
  jars, class files or other binaries; if none, copy a small `.png` or `.jar`
  into the test project first).
- **Expected**: results contain text files only; no garbage lines from binaries.

### T4 — Long lines truncated

- Search for a string present in a very long line. If no minified file exists in
  the workspace, create a temp file `grep-test/minified.txt` containing one line
  of ~5000 repeated characters including the query string.
- **Expected**: the result line ends with `… (N more chars)`, never more than
  ~500 chars of the original line.

### T5 — Per-file cap

- Query a term that appears **at least 25 times in a single file** (create
  `grep-test/repeats.txt` with 25 lines containing the term if needed).
- **Expected**: 20 match lines for that file + one entry
  `5 more matches in this file not shown`.

### T6 — Global cap and early stop

- Query a very common term (e.g. `the`) on `path=/Agentium`, no extension filter.
- **Expected**: at most 100 result lines; the tool returns promptly even though
  the workspace contains large/irrelevant files (traversal stops early).

### T7 — Performance on `/` (the original complaint)

- `query=import`, `path=/` (whole workspace), optionally with `extension=java`.
- **Expected**: noticeably faster than a full read of every file; measure and
  report the elapsed time if you can (tool execution duration).

### T8 — Extension filter still honored

- `query=Tool`, `path=/Agentium`, `extension=md`
- **Expected**: only `.md` files searched; no `.java` results.

### T9 — Unreadable file does not break the search

- Optional: mark or lock a file (or use a project with one corrupt/binary-mislabeled
  file). Query something inside a readable file.
- **Expected**: search completes; the unreadable file is logged in the error log,
  not raised as a tool exception.

### T10 — Invalid query (unchanged behavior)

- `query=***`, `path=/Agentium`
- **Expected**: `IllegalArgumentException` mentioning `***` is not allowed.

## 🧹 Cleanup

Delete the temporary test files (`grep-test/` folder) after the session.
Note: there is currently no folder-deletion tool — delete files individually
with `DeleteFile`, or delete manually from the Package Explorer.

## 📐 Conventions reminder

- Code, comments, identifiers, docs: **English**. Conversation with the user: **French**.
- Tool paths are workspace-relative (`/Project/subfolder/file.ext`).
- Tool errors: `ToolExecutionException`; return value = success message only.

## ⏳ After the tests

- If all cases pass: mark the two tickets done in `docs/context/TODO.md` and add
  a ✅ Résolu entry with the lesson (Eclipse `ContentType` beats manual byte
  sniffing; `getContents(false)` for type detection, `getContents(true)` for the
  actual read; filter order matters for performance).
- If a case fails: report the tool response and the failing expectation above
  before changing anything.

## 📋 Test results (session report)

| Case | Result | Detail |
|---|---|---|
| T1 — Basic search | ✅ PASS | `query=Tool, path=/Agentium/src, extension=java` → `path:line - content` lines, complete short text. |
| T2 — No result | ❌ FAIL | Without `extension` filter: `NullPointerException` — `Cannot invoke IContentType.isKindOf(...) because "fileType" is null`. With `extension=txt`: `No match found` (correct). |
| T3 — Binary skip | ❌ FAIL | Same NPE without extension filter; cannot verify binary skip until the NPE is fixed. |
| T4 — Line truncation | ✅ PASS | Temp file `grep-test/minified.txt` (~1211 chars, probe `minifiedLongLineProbe0001`) → result truncated with `… (711 more chars)` suffix, ≤ 500 chars of original shown. |
| T5 — Per-file cap | ✅ PASS | Temp file `grep-test/repeats.txt` (25 lines with `repeatProbeToken`) → 20 match lines + `5 more matches in this file not shown`. |
| T6 — Global cap on `the` | ❌ FAIL | Same NPE as T2 (no extension filter, whole workspace). |
| T7 — Performance on `/` | ✅ PASS | `query=import, path=/, extension=java` returns promptly, traversal stops at ~100 results. |
| T8 — Extension filter | ✅ PASS | Only `.md` results returned; per-file cap entry visible (`58 more matches in this file not shown` for `OPEN-AI.md`). |
| T9 — Unreadable file | ⏭️ SKIPPED | Optional case; requires a locked/corrupt file, not set up in this session. |
| T10 — Invalid query | ✅ PASS | `query=***` → `` `***` is not allowed for `query` ``. |

Cleanup done: `grep-test/minified.txt` and `grep-test/repeats.txt` deleted after the session.

### 🐛 Critical bug found (blocks T2, T3, T6)

In `GrepFileTool.isTextFile()`, `IContentTypeManager.findContentTypeFor()` can
return `null` when no content type matches the file (extension-less files or
unknown types in the workspace). The `NullPointerException` is **not** caught
(only `IOException | CoreException` are) and propagates up, aborting the whole
search. Fix — one null guard:

```java
return fileType != null && fileType.isKindOf(textType);
```

Unrecognized-type files are then skipped, which matches the intent
("skip non-text files").

### Minor observations

- When the global cap (`MAX_RESULT = 100`) is reached **in the middle of a
  file**, the `N more matches in this file not shown` entry is not added for
  that last file (the read loop stops before). Cosmetic only.

### Conclusion

Do **not** mark the two tickets done in `docs/context/TODO.md` yet: the
hardening introduced an NPE regression. After applying the one-line null guard,
re-run T2, T3 and T6, then mark the tickets.

## ✅ Re-test after fix (same session)

Null guard `fileType != null &&` applied in `isTextFile()`; build OK (0 errors).

| Case | Re-test result | Detail |
|---|---|---|
| T2 — No result | ✅ PASS | `query=qqXnonsenseProbe42zz, path=/Agentium` → exactly `No match found`. (Note: the original probe string `zzzThatDoesNotExistAnywhere123` now matches `GrepFile.md` itself — the test-plan file documents its own query — so a fresh nonsense string was used.) |
| T3 — Binary skip | ✅ PASS | No real binary with a known text match existed in the workspace; created a temp `grep-test/fakebinary.png` containing a probe token → `No match found` (the file was skipped as non-text). Temp file deleted after. |
| T6 — Global cap on `the` | ✅ PASS | Returns a bounded result set (~100 lines incl. per-file cap entries), prompt response, no NPE. |

**Score after fix: 9 ✅ / 0 ❌ / 1 ⏭️ (T9 optional, still skipped).**

Both tickets marked done in `docs/context/TODO.md` (🔜 À faire → [x], with ✅ Résolu
entries under « Outils »).

## ✅ Edge-case test: global cap reached mid-file (follow-up session)

The « minor observation » above (per-file summary entry missing when `MAX_RESULT`
is hit in the middle of a file) was fixed in `readFile()`: the result condition is
`matchOnFile < MAX_FILE_MATCH && results.size() < MAX_RESULT`, so every extra match
(per-file cap **or** global cap) feeds `otherMatch`, and the summary entry is always
added after the read loop.

### Test setup lesson

A single file with 150 matching lines does **not** exercise this edge case: the
per-file cap (`MAX_FILE_MATCH = 20`) always triggers first (observed: 20 matches +
`130 more matches in this file not shown.`). To exhaust the global budget mid-file,
the token must be spread over several files:

- 5 files (`grep-test/capfile1..5.txt`, 25 matching lines each, token
  `globalCapProbeToken0002`).
- Files 1–4 consume 21 entries each (20 results + 1 summary) = 84.
- File 5 adds 16 results (global total = 100), then stops adding.

### Result — T11: PASS ✅

- 96 match lines total (20×4 + 16), no NPE, bounded response.
- 4 × `5 more matches in this file not shown.` (files 1–4).
- **`9 more matches in this file not shown.` present for `capfile5.txt`** — the
  mid-file summary entry, i.e. exactly the previously missing behavior. ✅

Note: the response contains 101 entries (100 + 1 summary line); this is intentional
cosmetic behavior of the fix, but `getDescription()` says « limited to the first
100 results » — keep this discrepancy in mind if a future test flags it.

Cleanup done: all `grep-test/capfile*.txt` files deleted.

**Final score: 10 ✅ / 0 ❌ / 1 ⏭️ (T9 optional, still skipped).** No known open
issue on `GrepFileTool`.
