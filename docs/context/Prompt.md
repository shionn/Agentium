# Contexte du projet Agentium — Système de prompts

> Document de reprise : résumé des analyses, décisions et points ouverts.
> Dernière mise à jour : `WritePlan` implémenté ; chat possible avec projet seul (fichier optionnel) ;
> TODO `RequestBuilder` supprimé du code. Reste : backlog robustesse + suppression des anciens
> `{mode}.system.prompt.md`. HTTP : `getMaxRetries()` supprimé, sysout de debug retiré,
> `Math.max(1, timeout)` documenté tel quel ; `ILog` introduit dans `PromptReader`.

## 1. Architecture du système de prompts

Pipeline de construction de la requête : `agentium.core.model.request.builder.RequestBuilder#build()`

1. `messages.add(system)` — system prompt chargé par `agentium.core.prompt.PromptReader#readSystemPrompt()`
2. `messages.add(user)` — user prompt chargé par `PromptReader#readUserPrompt()`
3. `messages.addAll(history)` — historique de conversation (`agentium.core.chat.History`)

`PromptReader` résout les fichiers par convention : `META-INF/{mode}.{system|user}.prompt.md`
(`mode` = `settings.getMode().name().toLowerCase()`).
✅ **Fait** : `PromptReader#readSystemPrompt()` lit désormais `META-INF/system.prompt.md`
sans préfixe de mode ; seul le user prompt garde le préfixe `{mode}.`.

Les API LLM sont **stateless** : system + user prompt + historique complet sont renvoyés à chaque appel
API (y compris à chaque tour d'outil, via la récursion `ChatService#chat(null)`). C'est normal et
inévitable — coût en tokens équivalent à l'approche "stocker dans l'historique" (celle de Copilot).

## 2. Modes (`agentium.core.mode.Mode`)

| Mode | Prompt système | Prompt utilisateur | Outils |
|---|---|---|---|
| Ask | `system.prompt.md` (unifié) ✅ | `ask.user.prompt.md` ✅ | lecture seule |
| Agent | `system.prompt.md` (unifié) ✅ | `agent.user.prompt.md` ✅ | édition de fichiers |
| Plan | `system.prompt.md` (unifié) ✅ | `plan.user.prompt.md` ✅ | artefact (`WritePlan` ✅ implémenté), sans édition |

**Nouvelle architecture (décidée)** : un SEUL system prompt mode-indépendant
(`META-INF/system.prompt.md`) + les règles spécifiques à chaque mode dans les `<modeInstructions>`
des user prompts. Avantages : zéro ambiguïté/contradiction dans le system, préfixe 100 % stable
entre les modes (meilleure réutilisation du cache KV), source unique pour le commun.
✅ `PromptReader#readSystemPrompt()` lit bien `META-INF/system.prompt.md` sans préfixe de mode.
✅ Les anciens fichiers `{ask,agent,plan}.system.prompt.md` ont été **supprimés** — plus que 4
fichiers dans `META-INF/` : `system.prompt.md` (unifié) + `{ask,agent,plan}.user.prompt.md`.
Fin de la migration des prompts.

**Historique** : seuls `ask.*` et `agent.*` existaient initialement ; les 6 fichiers ont ensuite
été créés puis les 3 `*.system.prompt.md` supprimés (cf. ci-dessus). La garde `is == null` dans
`PromptReader#readRaw` reste néanmoins conseillée par précaution (backlog).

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
- `system.prompt.md` : ✅ créé (unifié). Contenu : identité Agentium, `<instructions>` neutre
  (avec mention explicite que les `<modeInstructions>` du message user priment), `<toolUseInstructions>`
  communes (chemins workspace-relative, pas de terminal — les règles terminal sont côté Agent),
  `<contextGathering>` version légère, `<inlineLineNumbers>`.
- `ask.user.prompt.md` : ✅ enrichi. `<modeInstructions>` contient désormais : règles read-only +
  « Follow the user's intent rather than every instruction literally » + pas d'outils d'édition/terminal
  + `<codesearchModeInstructions>` (déplacé de l'ancien ask.system.prompt.md).
- `agent.user.prompt.md` : ✅ enrichi. `<modeInstructions>` contient désormais : « Follow the user's
  requirements carefully & to the letter », règles d'action (« take action when possible », suivre son
  plan immédiatement), recherche THOROUGH, règles terminal, `<makingCodeChanges>` et `<taskTracking>`
  (déplacés de l'ancien agent.system.prompt.md).
- `plan.user.prompt.md` : ✅ enrichi. Ajout : « Follow the user's requirements carefully & to the
  letter », recherche THOROUGH, `<plan_requirements>` (étapes ordonnées avec fichiers/symbols réels,
  dépendances, risques, stratégie de vérification — déplacé du `<planMode>` de l'ancien
  plan.system.prompt.md).
- `plan.user.prompt.md` (création initiale) : adapté de la capture Copilot `3-plan-prompt-user.raw` :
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

## 4. Bugs et points ouverts (PromptReader / RequestBuilder) — clos / acceptés en l'état

1. ✅ **Architecture unifiée en place** : `PromptReader#readSystemPrompt()` lit
   `META-INF/system.prompt.md` (unifié), `readUserPrompt()` lit `META-INF/{mode}.user.prompt.md`.
   Les anciens `{mode}.system.prompt.md` ne sont plus lus.
2. ✅ **`WritePlan` implémenté** (`src/main/agentium/core/tool/WritePlanTool.java`, déclaré dans
   l'enum `Tool`, `getModes()` → `Mode.Plan` seul) : l'IA fournit `name` + `content`, l'outil calcule
   l'emplacement `/<project>/plans/<slug>.md` (`ParameterReader#readPlanPath` : slugification
   `[^a-z0-9]+` → `-`, `readRequiredValuedStringParam` refuse nom vide, ré-appel = écrasement).
   `plan.user.prompt.md` n'a plus rien à nettoyer — le workflow `WritePlan` est désormais réel.
3. 🟡 **Robustesse `PromptReader` acceptée en l'état** (le cas nominal fonctionne) :
   - pas de garde `is == null` dans `readRaw` (NPE si un fichier de prompt manque) ;
   - NPE si `Context#getProjectName()` est null (`{PROJECT}` et chemin `/null/.agentium/...`) ;
   - `{AGENT_MD_CONTENT}` doit être seul sur sa ligne (test `equals` strict, pas de `.trim()`) ;
   - ✅ le fallback "No AGENTS.md found" **ne masque plus les vraies erreurs** :
     `readFile` loggue l'`IOException`/`CoreException` via `ILog` (`Platform.getLog(...)`)
     avant de retourner le fallback → la cause réelle est visible dans la vue *Error Log*.
   → Backlog si un plantage survient (3 premiers points).
4. ✅ **TODO `RequestBuilder#buildUserMessage` — supprimé du code, décision actée** : le contexte
   `context:[PROJECT:x,FILE:y]` reste injecté une fois (mécanisme `previousProject`/`previousFile`,
   réinitialisé par `clear()`), jamais dans l'historique persistant. `FILE:` n'est émis que si un
   projet est présent (plus de virgule orpheline ; invariant : pas de fichier sans projet).
5. ✅ **Chat sans fichier sélectionné — OK** : `ChatView#runChat` garde `Context#isValued()`
   (`project != null`) ; `buildUserMessage` gère `file == null`, `PromptReader` n'utilise que le
   projet (aucun placeholder `{FILE}` dans `META-INF/`). Le fichier reste optionnel.

## 5. Enquête : confusion de mode après changement Ask ↔ Agent ↔ Plan — CLOSE ✅

**Conclusion** : le symptôme (réponse selon l'ancien mode après changement Ask ↔ Agent ↔ Plan)
est intrinsèque au **modèle local face à un historique contradictoire** — pas au code Agentium,
pas au cache KV llama.cpp. Éléments confirmés :
- Le KV cache de llama-server est strictement basé sur le préfixe ; il ne peut pas renvoyer
  d'instructions périmées (log `progress = 1.00` → prompt intégralement évalué).
- Le filtrage des outils par mode est correct (`WriteFileTool#getModes()` / `EditFileTool#getModes()`
  retournent `Mode.Agent` seul ; `buildTools()` et `readRaw()` lisent le même `settings.getMode()`).
- **Test décisif** : Copilot lui aussi s'est trompé après changement de mode sur le même serveur
  → le problème est intrinsèque au modèle, pas au code Agentium.

**Décision** : pas de mitigation pour l'instant — backlog : balise `[MODE: x]` en tête du system
prompt, rappel de mode par tour (`<reminderInstructions>` dans `RequestBuilder#buildUserMessage`),
marqueur de changement de mode dans l'historique.
Le vidage de l'historique au changement de mode reste **REJETÉ** (la conservation du contexte
entre les appels est une exigence forte, approche stateless assumée).
Bonne pratique utilisateur : démarrer une nouvelle conversation après un changement de mode.

## 6. Timeouts et résilience HTTP (`LlmClient` / `HttpUrlConnectionBuilder`)
- Timeouts : `connectTimeout` 15 s et `readTimeout` 180 s par défaut (`Settings`, valeurs par défaut
  déclarées dans `PreferenceInitializer` : `P_CONNECT_TIMEOUT_MS` = 15000, `P_READ_TIMEOUT_MS` = 180000).
  En streaming SSE, le read timeout se réarme à chaque chunk : il ne se déclenche que si le serveur
  reste silencieux > 180 s (p. ex. prefill très long d'un gros modèle avant le premier token)
  → `SocketTimeoutException`.
- ✅ **`Settings#getMaxRetries()` supprimé** : jamais utilisé, aucun retry n'était implémenté.
  Si des retries sont un jour voulus, réintroduire le setting avec la stratégie complète
  (quoi retryer, backoff, idempotence des tool calls).
- ✅ **`Math.max(1, timeout)` dans `HttpUrlConnectionBuilder#open` : comportement documenté**
  tel quel — une valeur 0 ou non saisie devient 1 ms, et non "pas de timeout". Volontaire :
  pas de timeout infini côté client.
- ✅ **`System.out.println(reqStr)` de debug retiré** de `LlmClient#stream` ; décision actée de
  ne pas y mettre de logger (les comparaisons de tokens vs logs llama.cpp ne servent plus).
- ℹ️ **Logging Eclipse** : le standard du bundle est `org.eclipse.core.runtime.ILog` via
  `Platform.getLog(...)` ; premier usage en place dans `PromptReader#readFile`.
  (`Platform.getLog(Class)` est toléré mais `Platform.getLog(Bundle)` est la forme recommandée.)

## 7. Conventions de langue (proposition AGENTS.md)

À mettre dans `/<PROJECT>/.agentium/AGENTS.md` :
- **Code** : toujours en anglais (code, commentaires, identifiants, commits, docs).
- **Conversations** : toujours répondre à l'utilisateur en **français** (explications, résumés,
  questions).

## 8. Références

- Code : `src/main/agentium/core/prompt/PromptReader.java`,
  `src/main/agentium/core/model/request/builder/RequestBuilder.java`,
  `src/main/agentium/core/chat/ChatService.java`, `src/main/agentium/core/mode/Mode.java`,
  `src/main/agentium/core/context/Context.java`,
  `src/main/agentium/core/tool/WritePlanTool.java` + `tool/parameter/ParameterReader.java`
- Prompts : `META-INF/system.prompt.md` (unifié) + `META-INF/{ask,agent,plan}.user.prompt.md`
  (les anciens `{ask,agent,plan}.system.prompt.md` sont obsolètes et non lus — supprimables)
- Captures Copilot : `docs/json-copilot/` (1-ask-*, 2-agent-*, 3-plan-prompt-system.md,
  3-plan-prompt-user.md, `all-mode.raw` = requête multi-modes Ask→Agent→Plan) — les fichiers
  `.raw` ont été renommés en `.md` (sauf `all-mode.raw`)
- Client HTTP : `src/main/agentium/core/client/LlmClient.java`,
  `src/main/agentium/core/client/HttpUrlConnectionBuilder.java`
- Préférences : `src/main/agentium/preferences/PreferenceInitializer.java` (valeurs par défaut :
  endpoint, modèle, timeouts)
- Tests : `src/test/agentium/core/chat/RequestTest.java`











