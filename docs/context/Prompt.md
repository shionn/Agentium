# Contexte du projet Agentium — Système de prompts

> Document de reprise : résumé des analyses, décisions et points ouverts.
> Dernière mise à jour : création des prompts du mode Plan (system + user) et intégration prévue de l'outil `WritePlan`.

## 1. Architecture du système de prompts

Pipeline de construction de la requête : `agentium.core.model.request.builder.RequestBuilder#build()`

1. `messages.add(system)` — system prompt chargé par `agentium.core.prompt.PromptReader#readSystemPrompt()`
2. `messages.add(user)` — user prompt chargé par `PromptReader#readUserPrompt()`
3. `messages.addAll(history)` — historique de conversation (`agentium.core.chat.History`)

`PromptReader` résout les fichiers par convention : `META-INF/{mode}.{system|user}.prompt.md`
(`mode` = `settings.getMode().name().toLowerCase()`).

Les API LLM sont **stateless** : system + user prompt + historique complet sont renvoyés à chaque appel
API (y compris à chaque tour d'outil, via la récursion `ChatService#chat(null)`). C'est normal et
inévitable — coût en tokens équivalent à l'approche "stocker dans l'historique" (celle de Copilot).

## 2. Modes (`agentium.core.mode.Mode`)

| Mode | Prompt système | Prompt utilisateur | Outils |
|---|---|---|---|
| Ask | `ask.system.prompt.md` ✅ | `ask.user.prompt.md` ✅ | lecture seule |
| Agent | `agent.system.prompt.md` ✅ | `agent.user.prompt.md` ✅ | édition de fichiers |
| Plan | `plan.system.prompt.md` ✅ | `plan.user.prompt.md` ✅ | artefact (`WritePlan`, à implémenter), sans édition |

**Historique** : seuls `ask.*` et `agent.*` existaient initialement. Les 6 fichiers de prompts
existent désormais ; la garde `is == null` dans `PromptReader#readRaw` reste néanmoins conseillée
par précaution.

## 3. Fichiers de prompts — décisions

### Structure du user prompt (inspirée des captures Copilot dans `docs/json-copilot/`)

Le user prompt de Copilot (cf. `1-ask-prompt-user.md`) est structuré en 3 parties :
1. Phrase d'introduction : *"When generating code, please follow these user provided coding
   instructions. You can ignore an instruction if it contradicts a system message."*
2. `<instructions>` avec les fichiers attachés (chez Copilot : `.github/copilot-instructions.md`)
3. `<modeInstructions>` — règles du mode, en fin, avec "must take precedence over any instructions above"

### Adaptation "à la sauce Agentium"

- Source des instructions projet : **`/<PROJECT>/.agentium/AGENTS.md`** (standard émergent,
  réutilisable par d'autres agents).
- Template : `ask.user.prompt.md` contient `{PROJECT}` (remplacé par le nom du projet) et
  `{AGENT_MD_CONTENT}` (ligne seule, remplacée par le contenu de l'AGENTS.md, sinon
  "No AGENTS.md found in the project").

### État actuel des fichiers

- `ask.user.prompt.md` : introduction + `<instructions>`/AGENTS.md + `<modeInstructions>` Ask
  (règles read-only). ✅ Correct.
- `agent.user.prompt.md` : introduction + `<instructions>`/AGENTS.md + `<modeInstructions>` minimal
  ("You are currently running in \"Agent\" mode."). ✅ Correct.
  - **Bug corrigé** : le fichier était initialement une duplication de ask.user.prompt.md
    ("strictly read-only", "Ask mode") qui aurait fait refuser les éditions par l'Agent.
- `plan.system.prompt.md` : ✅ créé. Adaptation du prompt Agent (identité Agentium, chemins
  workspace-relative, `<contextGathering>` THOROUGH) avec une section `<planMode>` qui remplace le
  `<makingCodeChanges>` résiduel du prompt Plan Copilot (incohérent : il décrit des tools d'édition
  alors que le mode Plan n'en a pas) : interdiction de modifier des fichiers, structure de plan
  attendue (étapes ordonnées avec fichiers/symbols réels, dépendances, risques, vérification).
- `plan.user.prompt.md` : ✅ créé. Adapté de la capture Copilot `3-plan-prompt-user.raw` :
  rôle PLANNING AGENT, `<stopping_rules>`, `<workflow>` itératif, `<plan_research>` (seuil 80 % de
  confiance), `<plan_style_guide>` (template de plan).
  - **Différence volontaire avec Copilot** : workflow en 4 étapes avec l'étape 3 "Save the plan
    with WritePlan" (absente chez Copilot) + bloc `<writePlanInstructions>` : `WritePlan` est la
    seule opération d'écriture autorisée en Plan ; jamais WriteFile/EditFile/terminal.

### Insight sur Copilot

Dans les captures Copilot, le mode Agent n'a **pas** de `<modeInstructions>` dans le prompt
utilisateur (`2-agent-prompt-user.md` ne contient que `<environment_info>` et `<workspace_info>`) :
Agent est le mode par défaut, son comportement est défini par le prompt système
(`agent.system.prompt.md` avec `<makingCodeChanges>`, `<taskTracking>`, etc.).
Seuls les modes spécialisés (Ask, Plan) ajoutent un `<modeInstructions>` supplétif.

## 4. Bugs et points ouverts (PromptReader / RequestBuilder)

1. ✅ **Prompts Plan créés** (system + user) — le NPE `readRaw` ne se déclenche plus pour Plan.
   La garde `is == null` dans `PromptReader#readRaw` reste conseillée par précaution.
   🔴 **L'outil `WritePlan` n'existe pas encore** : il n'est pas dans l'enum `Tool`
   (`src/main/agentium/core/tool/Tool.java`). À implémenter puis à déclarer dans `getModes()`
   avec `Mode.Plan` (et exclure `WriteFile` de Plan). Adapter `<writePlanInstructions>` si le
   schéma de l'outil a des paramètres contraignants (titre, chemin, contenu).
2. 🟠 **`Context#getProjectName()` peut être `null`** (avant tout clic dans l'explorateur) :
   `line.replace("{PROJECT}", null)` lève une NPE. Garder :
   ```java
   String project = Context.getInstance().getProjectName();
   if (project != null) {
       line = line.replace("{PROJECT}", project);
   }
   ```
   Idem dans `readFile` qui construit `/null/.agentium/AGENTS.md`.
3. 🟡 **`{AGENT_MD_CONTENT}` doit être seul sur sa ligne** — le test `"..."equals(line)` est strict ;
   une indentation dans le template casse la substitution silencieusement. Prévoir `.trim()`.
4. 🟡 **Le fallback "No AGENTS.md found" masque les vraies erreurs** (IOException | CoreException).
5. ℹ️ Un `TODO` existe dans `RequestBuilder#buildUserMessage` : décider si les contextes doivent
   être dans l'historique ou non. Actuellement le contexte `context:[PROJECT:x,FILE:y]` est injecté
   une fois (mécanisme `previousProject`/`previousFile`), réinitialisé par `clear()`.

## 5. Conventions de langue (proposition AGENTS.md)

À mettre dans `/<PROJECT>/.agentium/AGENTS.md` :
- **Code** : toujours en anglais (code, commentaires, identifiants, commits, docs).
- **Conversations** : toujours répondre à l'utilisateur en **français** (explications, résumés,
  questions).

## 6. Références

- Code : `src/main/agentium/core/prompt/PromptReader.java`,
  `src/main/agentium/core/model/request/builder/RequestBuilder.java`,
  `src/main/agentium/core/chat/ChatService.java`, `src/main/agentium/core/mode/Mode.java`,
  `src/main/agentium/core/context/Context.java`
- Prompts : `META-INF/{ask,agent,plan}.{system,user}.prompt.md`
- Captures Copilot : `docs/json-copilot/` (1-ask-*, 2-agent-*, 3-plan-prompt-system.md,
  3-plan-prompt-user.md) — tous les fichiers `.raw` ont été renommés en `.md`
- Tests : `src/test/agentium/core/chat/RequestTest.java`



