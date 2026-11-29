---
name: context
description: Manage the active context state. Use '/context load' to load the currently selected/open file into context and register it as the active context; use '/context save' to append to the context loaded in this conversation via `/context load`; if no `/context load` happened in this conversation, create a new context file. After any load/save, keep the context file updated on each subsequent instruction (only on notable changes) so it stays in sync with the conversation. The context file MUST live in the project's contexts/ folder, named `<slug>.md` (no date prefix).
source: [project]
---

# /context — état de contexte actif (load / save + live update)

## Modes

Invoked as one of:
- `/context load` — load the currently selected/open file into context and register it as the active context state.
- `/context save` — append to the context loaded in this conversation via `/context load`; if no `/context load` happened in this conversation, create a new context file.

The action after `/context` (`load` or `save`) selects the behavior.

## Règle obligatoire : emplacement du fichier de contexte

Le fichier de contexte **doit impérativement** résider dans le dossier `contexts/` du projet `ShionnAgent` (chemin absolu : `<projet>/contexts/<slug>.md`, sans préfixe de date).

- **Jamais** ailleurs (racine, `reference/`, `context/`, `~/.peon/`, etc.).
- Au `load` : si le fichier sélectionné n'est **pas** dans `contexts/`, ne pas le charger comme état de contexte — rappeler la règle et demander à l'utilisateur s'il veut quand même procéder ou créer un état de contexte dans `contexts/`.
- Au `save` : créer le fichier **dans `contexts/`**, jamais ailleurs.

## État de contexte persistant (shared state)

`~/.peon/context-state.json`:
```json
{ "createdAt": "...", "activeFile": "/abs/path", "lastSavedAt": "..." }
```
- `activeFile` = the file loaded via `/context load` **in the current conversation** (empty string if no `/context load` has happened in this conversation). A persisted value from a previous conversation is stale and must be ignored unless the current conversation loaded the same file.
- Read it: `cat ~/.peon/context-state.json 2>/dev/null || echo '{}'`.
- Write it: use the python helper below.

## /context load

1. **Target file (obligatoirement dans `contexts/`):**
   - Prefer the file currently open/selected in the agent's view ("File selected").
   - If the user forces a path, use it.
   - **Si le fichier n'est PAS dans `contexts/` du projet, ne pas le charger comme état de contexte** — rappeler la règle et demander à l'utilisateur s'il veut quand même procéder ou créer un état de contexte dans `contexts/`.
   - If nothing is open and no path given, ask the user which file to load.
2. **Read it into context:**
   - Open file: `eclipseReadOpenFile`.
   - Workspace path: `eclipseReadFile` with the workspace-relative path.
   - Outside workspace: use an available read tool / disk tool.
3. **Retain a brief summary** in context: purpose, current state, TODOs.
4. **Register it as activeFile** in the state file (keep `createdAt` if present; set `lastLoadedAt` = now).
5. **Confirm:** `Context loaded → <absolute path>`.

State helper (run via shellRunCommand):
```
python3 - <<'PY'
import json, os
from datetime import datetime
p = os.path.expanduser('~/.peon/context-state.json')
state = {}
if os.path.exists(p):
    try:
        state = json.load(open(p))
    except Exception:
        state = {}
state.setdefault('createdAt', datetime.now().isoformat())
state['activeFile'] = '<ABS_PATH>'
state['lastLoadedAt'] = datetime.now().isoformat()
json.dump(state, open(p, 'w'), indent=2)
PY
```
Replace `<ABS_PATH>` with the file's absolute path.

## /context save

1. **Déterminer le fichier cible (règle importante) :**
   - Si la **conversation courante** contient un `/context load` (le plus récent), c'est le fichier chargé qui est la cible → on y append (pas de nouveau fichier).
   - Si la conversation courante **n'a jamais** fait de `/context load`, créer un nouvel état de contexte (étape 2).
   - **Ne pas** se fier à un `activeFile` persisté d'une conversation précédente : il est périmé tant qu'aucun `/context load` n'a eu lieu dans la conversation courante.
2. **Create a new file if needed (dans `contexts/`, obligatoire):**
   - Location: `contexts/` at the project root (disk path).
   - Name: `contexts/<slug>.md` (sans préfixe de date).
   - Frontmatter:
     ```
     ---
     title: "Contexte — <topic>"
     date: YYYY-MM-DD
     tags: [context]
     status: in-progress
     ---
     ```
   - Set `activeFile` to the new path; set `lastSavedAt` = now.
3. **Read existing content** if it exists (never overwrite).
4. **Append** a dated section:
   ```
   ## Mise à jour — YYYY-MM-DD

   ### Progression
   ...
   ### TODOs
   ...
   ### Décisions
   ...
   ```
5. **Confirm:** `Context saved → <path> (<timestamp>)`.

## Live update (after any load/save)

Once a context target is known (a file loaded via `/context load` in this conversation, or a new file created by `/context save`), on each subsequent instruction, update that file **only when something notable changes** in the conversation (new decision, new TODO, status change, new lesson). Append a short `## Mise à jour — date` block reflecting the current Progression / TODOs / Décisions. This keeps the file in sync with the conversation without adding empty lines. If no context has been loaded or saved in this conversation, do not write to any file until one is.

State helper (write only):
```
python3 - <<'PY'
import json, os
from datetime import datetime
p = os.path.expanduser('~/.peon/context-state.json')
state = {}
if os.path.exists(p):
    try:
        state = json.load(open(p))
    except Exception:
        state = {}
state['lastSavedAt'] = datetime.now().isoformat()
json.dump(state, open(p, 'w'), indent=2)
PY
```
