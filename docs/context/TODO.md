# TODO — Points en suspens

> Complément de `Prompt.md` : liste des points restants, par priorité.
> Le système fonctionne en l'état — rien de bloquant.
> Dernière mise à jour : persistance de l'historique terminée et validée (voir `History.md`) ;
> `GrepFileTool` / `SearchFilesTool` validés en conditions réelles après relancement d'Eclipse.
> Ajout de trois nouveaux chantiers : complétion des outils, support MCP, mode « Maître d'œuvre ».
> Séance « quick-wins » : `TRUNCATE_EXISTING`, retry setting, `Math.max(1, timeout)` documenté,
> sysout retiré, logging `ILog` ajouté dans `PromptReader`.

## ✅ Nettoyage immédiat

- [x] **Supprimer les anciens `META-INF/{ask,agent,plan}.system.prompt.md`** — FAIT
  Obsolètes, non lus depuis l'adaptation de `PromptReader#readSystemPrompt()` (system unifié
  `META-INF/system.prompt.md`). Les fichiers ont bien été supprimés.

## ✅ RÉSOLU — Persistance de l'historique / reprise de session

Détail complet, décisions et validation en conditions réelles : voir `docs/context/History.md`.

- [x] **Sauvegarde / rechargement des sessions** — FAIT : un fichier JSON par session dans
  `Platform.getStateLocation(bundle)/sessions/`, sauvegarde en fin de génération (`DONE`),
  `SessionStore` (init, create, load, save), `RequestBuilder` construit depuis `session.messages()`.
- [x] **Combo « Historique » dans `ChatView`** — FAIT : `HistoryCombo` (largeur fixe via
  `GridData#widthHint`, liste des 20 dernières sessions, sélection → `loadSession` + replay).
- [x] **Renommage de session** — FAIT : clic droit sur le Combo → `InputDialog` JFace avec
  validator (non vide, max 50), `setTitle` + `saveCurrentSession`.
- [x] **Bouton « Historique » créé** — câblé via `HistoryCombo` ; `reset()` sur New Session.
- [ ] **`TRUNCATE_EXISTING` dans `SessionStore#saveCurrentSession`** (+ nom de fichier unique) :
  `CREATE` seul ne tronque pas → JSON corrompu si le nouveau texte est plus court ; le nom de
  fichier (date de création à la seconde) peut collisionner entre deux sessions de la même
  seconde. Ticket restant de la feature.

## 🟡 Backlog — robustesse `PromptReader` (se déclenche si un plantage survient)

- [ ] **Garde `is == null` dans `PromptReader#readRaw`** : NPE si un fichier de prompt manque
  dans `META-INF/` (le `BufferedReader` plante sur un `InputStream` null).
- [ ] **Garde `Context#getProjectName() == null`** : `line.replace("{PROJECT}", null)` lève une NPE
  et `readFile` construit le chemin `/null/.agentium/AGENTS.md`. Nécessaire si un jour
  `Context#isValued()` est relaxé pour permettre le chat sans projet sélectionné
  (en l'état, `ChatView#runChat` exige un projet → non bloquant).
- [ ] **`.trim()` sur la ligne `{AGENT_MD_CONTENT}`** : le test `"..."equals(line)` est strict ;
  une indentation dans un template casse la substitution silencieusement.
- [x] **Le fallback "No AGENTS.md found" masquait les vraies erreurs** — FAIT :
  `readFile` loggue désormais l'`IOException`/`CoreException` via `ILog` (`Platform.getLog(...)`)
  avant de retourner le fallback. Note : nommer le champ `lgger` → `log` (typo) et le rendre
  `static final` par cohérence avec les autres classes du bundle.

## ✅ RÉSOLU — incident « erreur silencieuse » SSE (voir `SESSION.md`)

- [x] **Correctif « exception avalée » dans `LlmClient#stream`** — FAIT et validé en
     conditions réelles (l'erreur s'est affichée dans la conversation au lieu d'être muette).
- [x] **Cause racine identifiée et corrigée** : ce n'était PAS un timeout socket —
     llama.cpp envoie des lignes keep-alive SSE (`:`) pendant le prompt processing ;
     `SseParser` levait `IOException("invalide data <:>")`. Correctif : skip des lignes
     commentaire dans `SseReader` + `SseParser#isComment`, tests de régression
     `SseReaderTest` / `SseParserTest#testIsComment_keepAliveLine`.
- [x] **Nouveau `SESSION.md`** créé (remplace l'ancien, fusionné dans `TODO.md`).
- [x] **Vérifier `agentium.readTimeoutMs`** — FAIT : la valeur par défaut est définie dans
     `PreferenceInitializer` (`P_READ_TIMEOUT_MS` = 180000, `P_CONNECT_TIMEOUT_MS` = 15000) ;
     la cause racine de l'incident était le keep-alive, pas le timeout.

## 🟡 À vérifier — outils fichiers

- [ ] **`ToolTest#testToolRequiredParameters`** toujours vert (parcourt `Tool.values()`,
     code relu et cohérent — confirmer à l'exécution).
- [x] **Vérifier l'injection des tools dans la requête** — RÉSOLU : `RequestBuilder#buildTools()`
     vient de `settings.getMode().getTools()` (pas de l'enum `Tool`), donc `DeleteFile` /
     `MoveFile` sont injectés selon le mode. Rien à faire.
- [ ] **Documenter l'inventaire des outils** : `docs/context/Prompt.md` ne contient aucun
     inventaire de tools (il traite de l'architecture des prompts) — ticket reformulé.
     Soit créer une section « Tools disponibles » (par mode, avec `DeleteFile` / `MoveFile` /
     `WritePlan`), soit laisser l'enum `Tool` comme source unique de vérité. À trancher ;
     faible priorité.
- [ ] **Nettoyage résiduels `/Test`** : d'éventuels dossiers vides (`/Test/foo`, `/Test/a`)
     subsistent — pas d'outil de suppression de dossier.

## ✅ RÉSOLU — Bugs `GrepFiles` / `SearchFiles`

- [x] **`ITool#pathToRessource` casse les sous-dossiers** — RÉSOLU et validé en conditions
     réelles après relancement d'Eclipse. Le tool passe par `ParameterReader#readRessourcePath`
     (`root.findMember(new Path(path))` + `ToolExecutionException("Resource not found: ...")`).
     `ITool#pathToRessource` supprimé : plus aucun usage dans les sources.
- [x] **Migrer `SearchFilesTool`** — FAIT : le tool utilise `new ParameterReader(parameters)
     .readRessourcePath("path")` (même approche que `GrepFileTool`). L'anomalie observée
     (recherche `GrepFile`/`SESSION.md` sur `/Agentium` → `[]`) avait la même cause.
- [ ] **Durcissement `GrepFileTool`** : tronquer les lignes trop longues (JS minifié = lignes géantes),
     cap de résultats par fichier, skipper les binaires, éviter le `results.toString()` mono-chaîne géant.

## 🟡 Backlog — HTTP (`LlmClient` / `HttpUrlConnectionBuilder`)

- [x] **`Settings#getMaxRetries()`** — FAIT : **supprimé** (jamais utilisé, aucun retry
     implémenté). Si des retries sont un jour voulus, réintroduire le setting avec la stratégie
     (quoi retryer, backoff, idempotence).
- [x] **`System.out.println(reqStr)` de debug** — FAIT : **retiré** de `LlmClient#stream` ;
     décision actée de ne pas introduire de logger pour ça (les comparaisons de tokens ne
     servent plus). Rappel : le logging Eclipse se fait via `ILog` / `Platform.getLog(bundle)`
     (déjà en place dans `PromptReader`).
- [x] **`Math.max(1, timeout)` dans `HttpUrlConnectionBuilder#open`** — FAIT : comportement
     documenté tel quel (0 / non saisi → 1 ms, et non "pas de timeout").

## 🟢 Backlog — confusion de mode (seulement si le symptôme se reproduit)

- [ ] **Balise `[MODE: x]` en tête du system prompt** : divergence dès le token 0 + signal explicite.
- [ ] **Rappel du mode par tour** : réinjecter un `<reminderInstructions>` dans le dernier message
  user de `RequestBuilder#buildUserMessage`.
- [ ] **Log du mode à chaque build** dans `RequestBuilder#build()` (`[RequestBuilder] mode=...
  historySize=...`) pour diagnostic.
- Rappel : le vidage de l'historique au changement de mode reste **REJETÉ** (exigence de
  conservation du contexte). Bonne pratique : nouvelle conversation après changement de mode.

## 🎼 Nouveau mode — « Maître d'œuvre » (4ᵉ mode, à côté de Ask / Plan / Agent)

Mode orchestrateur : l'assistant analyse, découpe la tâche, rédige les plans et les
instructions de modification, mais **l'utilisateur écrit le code lui-même**.

**À spécifier / trancher** :
- **Outils autorisés** : lecture seule + planification — `ReadFile`, `GrepFiles`, `SearchFiles`,
  `ListProject`, `FindReferences`, `WritePlan`. Surtout **PAS** `EditFile`, `WriteFile`,
  `DeleteFile`, `MoveFile` : même exigence « aucun outil d'écriture » qu'Ask/Plan
  (cf. javadoc de `Mode`).
- **Prompt système dédié** : rôle d'orchestrateur — proposer du code à coller, jamais
  affirmer « j'ai modifié le fichier ». À voir : fichier `META-INF/*.system.prompt.md`
  séparé ou section conditionnelle dans le system unifié `META-INF/system.prompt.md`.
- **Format des réponses** : blocs de code annotés, chemins explicites, étapes numérotées
  appliquées par l'utilisateur ; éventuel suivi d'avancement (« as-tu appliqué l'étape 2 ? »).
- **Nom / label** : le code est en anglais, l'UI en français (cf. AGENTS.md) — trancher
  l'identifiant d'enum vs le `label` affiché (ex. `MASTERPIECE` / « Maître d'œuvre »).
- **Persistance / replay** : rien de spécifique attendu, mais vérifier que le replay
  d'historique reste lisible avec ce mode.

## 🔮 Backlog — intégrations externes

- [ ] **Support MCP (Model Context Protocol)** : évaluer puis intégrer un client MCP pour
  exposer des tools externes à l'agent. Points à spécifier d'abord : transports (stdio /
  HTTP+SSE), où stocker la configuration (pref Eclipse ? `META-INF/` ?), mapping des tools MCP
  ↔ `ITool` / enum `Tool`, rattachement aux `Mode`, et gestion des erreurs / timeouts
  (cohérent avec le backlog HTTP existant). À reconsidérer **après** « Compléter les outils » :
  la valeur du MCP dépend de la couverture des tools natifs.

## ✅ RÉSOLU — Convention des noms de paramètres des tools (camelCase)

**Décision actée : camelCase partout.** Le renommage `search`/`replace` → `search_text`/
`replace_text` (`EditFileTool`) avait introduit un snake_case isolé ; corrigé en
**`searchText` / `replaceText`** pour retrouver la cohérence avec les 9 autres tools.

**Raisonnement retenu** : le nom de paramètre du schéma JSON est la seule chose que le LLM
*émet* ; les descriptions sont du texte qu'il *lit*. L'argument esthétique (« searchText
ressort mieux ») ne portait donc pas — ce qui compte est que schéma et descriptions utilisent
la même forme. La clarté sémantique (le mot « text » explicite, plus de `replace` ambigu)
est conservée, et la casse redevient homogène.

**Changements appliqués** (vérifiés dans le code) :
- `EditFileTool#getParameters` : `required("searchText", "replaceText")` + les deux
  `properties` alignées.
- `ParameterReader#readEdits` : les deux clés de lecture mises à jour.
- Textes visibles par le LLM alignés : `DESCRIPTION`, `REPLACE_DESCRIPTION`,
  `OVERLAPPING_EXCEPTION` — plus aucune occurrence de `search_text`.
- `SearchReplace` et variables locales gardent `search`/`replace` (internes, non visibles).

**Inventaire des clés après uniformisation** (toutes en camelCase) :
`filePath` (EditFile, WriteFile, DeleteFile, ReadFile), `edits` → `searchText`/`replaceText`
(EditFile), `content` (WriteFile, WritePlan), `sourcePath`/`targetPath` (MoveFile),
`startLine`/`endLine` (ReadFile), `query`/`path`/`extension` (GrepFile),
`query`/`path`/`limit` (SearchFiles), `name`/`content` (WritePlan), `target`/`project`
(FindReferences), ListProject : aucun.

**Note MCP** : la norme MCP/JSON Schema penche davantage vers le snake_case. Si le support MCP
est un jour implémenté (backlog « intégrations externes »), réviser cette décision à ce moment-là
— la cohérence interne prime tant qu'Agentium n'expose pas d'outils via MCP.

**Validation** : à confirmer en environnement réel (Clean + relance d'Eclipse faits, test en
mode Agent avec une édition de fichier, idéalement un cas `replaceText` vide = suppression).

**État actuel des clés (inventaire vérifié dans le code)** :

| Tool | Clés |
|---|---|
| `EditFileTool` | `filePath`, `edits` → items : **`search_text`**, **`replace_text`** |
| `WriteFileTool` | `filePath`, `content` |
| `DeleteFileTool` | `filePath` |
| `MoveFileTool` | `sourcePath`, `targetPath` |
| `ReadFileTool` | `filePath`, `startLine`, `endLine` |
| `GrepFileTool` | `query`, `path`, `extension` |
| `SearchFilesTool` | `query`, `path`, `limit` |
| `WritePlanTool` | `name`, `content` |
| `FindReferencesTool` | `target`, `project` |
| `ListProjectTool` | (aucun) |

→ Un seul tool (`EditFileTool`) est en snake_case, sur 2 clés imbriquées ; les 9 autres sont
en camelCase (monosyllabes ou composés : `filePath`, `sourcePath`, `startLine`…).

**Options** :
- **(a) Revenir en camelCase partout** : `searchText` / `replaceText`. Cohérent avec les 9
  autres tools et avec les conventions Java. Coût : le LLM a peut-être « appris » `search_text`
  dans les conversations en cours — mais une erreur de clé remonte proprement
  (`searchText is required`) et le modèle corrige au tour suivant, donc faible risque.
- **(b) Passer tout le monde en snake_case** : cohérent avec la norme JSON Schema / MCP où le
  snake_case est majoritaire. Coût : 9 tools à retoucher + tous les `readXxxParam("...")` +
  les descriptions ; divergence avec le camelCase du reste du code Java.
- **(c) Ne rien faire** et accepter la cohabitation (1 tool sur 10 diffère). Pas recommandé :
  c'est exactement le genre d'incohérence qui génère des erreurs d'appel côté LLM.

**Recommandation : option (a)** — `searchText` / `replaceText`. Raison : 9 tools sur 10 sont
 déjà en camelCase, le coût de changement est minimal (2 clés + 2 lectures dans
 `ParameterReader#readEdits` + la `DESCRIPTION` et les 3 constantes de description), et la
 cohérence avec le reste du code Java prime sur la norme MCP (qui ne concernera Agentium que
 si le support MCP est implémenté — voir le backlog « intégrations externes »).

**Points d'attention si option (a)** :
- Mettre à jour **ensemble** : `EditFileTool#getParameters` (clés `required` + `properties`),
  `ParameterReader#readEdits` (2 clés), `DESCRIPTION` / `SEARCH_DESCRIPTION` /
  `REPLACE_DESCRIPTION` / `OVERLAPPING_EXCEPTION` (vocabulaire dans les textes visibles du LLM).
- Les `SearchReplace` et variables locales peuvent garder `search`/`replace` (internes).
- Clean + relance d'Eclipse après le changement (piège du build obsolète déjà rencontré).
- Pas de migration de données : le replay d'historique affiche les tool calls sans les
  ré-exécuter, donc les sessions JSON existantes ne sont pas impactées.

## 🔜 Backlog — outils à implémenter

- [ ] **`ReadProjectProblems`** : conseiller prioritaire — lire les markers/problèmes
     Eclipse pour que l'agent auto-vérifie sa compilation après `EditFile`.
- [ ] **Compléter les outils** : plusieurs entrées sont déjà commentées dans l'enum `Tool`
     (`AskUser`, `BuildProject`, `CopyFile`, `FindJavaType`, `FindResource`, `ReadConsoleLog`,
     `ReplaceLines`, `RunTests`, `SearchWeb`, `TypeHierarchy`, `RefreshProject`).
     Priorité suggérée : `BuildProject` / `RunTests` (auto-vérification) puis `ReadConsoleLog`
     (diagnostic). À trancher au cas par cas : valeur réelle vs redondance avec l'API JDT /
     markers Eclipse déjà accessibles.

## ✨ Fonctionnalités

- [ ] **Gestion des SKILLS** : mécanisme type « skills » (instructions réutilisables
     chargées à la demande dans le prompt, ex. fichiers `skills/*.md` scopés projet ou
     utilisateur, sélection par l'agent ou l'utilisateur). À spécifier d'abord :
     emplacement des skills (`.agentium/skills/` ? store Eclipse ?), format, mode
     d'activation (auto par correspondance, explicite via commande, ou injection
     systématique), interaction avec le system prompt unifié `META-INF/system.prompt.md`.
- [ ] **Bouton « Compresser » de `ChatView`** (créé mais non câblé) : compression de
     l'historique pour réduire le nombre de tokens — résumer les vieux tours (ou les
     tool messages verbeux) et remplacer par un résumé, en conservant les instructions
     récentes intactes. Se conçoit maintenant que la persistance existe (compression
     avant/au stockage) ; voir aussi la pref `agentium` éventuelle de seuil de tokens.

## ℹ️ Micro-détails (optionnel)

- [ ] **`WritePlanTool` : `content` vide accepté** (crée un `.md` vide) — passer par
  `readRequiredValuedStringParam("content")` si on veut être strict.
- [x] **Boutons « Compresser » et « Historique » de `ChatView`** — « Historique » câblé
  (voir « Persistance » ci-dessus) ; « Compresser » promu en fonctionnalité (voir ✨).
- [ ] **`GrepFiles` sur `/` trop lent** : la traversée complète du workspace lit chaque fichier
  ligne à ligne (voir section « ✅ RÉSOLU — Bugs `GrepFiles` / `SearchFiles` »).
