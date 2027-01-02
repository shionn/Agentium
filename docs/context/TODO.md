# TODO — Points en suspens

> Complément de `Prompt.md` : liste des points restants, par priorité.
> Le système fonctionne en l'état — rien de bloquant.
>
> **Sommaire**
> - [🔜 À faire](#-à-faire) — outils, fonctionnalités, tests, bugs repérés, micro-détails
> - [🎼 Chantiers à spécifier](#-chantiers-à-spécifier) — MCP
> - [🟡 Backlog conditionnels](#-backlog-conditionnels) — ne se déclenchent que sur symptôme
> - [✅ Résolu](#-résolu) — journal (décisions et leçons conservées)
>
> Dernière mise à jour : **passe de relecture des descriptions des tools soldée** — les 16 tools
> ont des descriptions homogènes (verbe + effet + quand utiliser, renvois croisés entre tools qui se
> recoupent : `SearchFiles` ↔ `GrepFiles`, `WriteFile` ↔ `EditFile`, `FindReferences` = Java only).
> Pur texte, aucun changement de comportement, 42 tests verts. Détail dans ✅ Résolu.
> Précédent : **warnings de build résiduels soldés** — plus qu'**un seul** warning
> (`build.properties:1`, volontaire) : `URL(String)` déprécié → `new URI(url).toURL()`
> (`HttpUrlConnectionBuilder`, non cassant : signature `throws URISyntaxException` déjà en place),
> `@SuppressWarnings("unchecked")` sur `ToolExecutionException#received`, `@SuppressWarnings("unused")`
> sur les lambda `ChatView`, champs morts de `FakeHttpURLConnection` retirés. Compilation des tests
> corrigée au passage (`throws URISyntaxException` manquant dans `LlmClientStreamTest`). 42 tests
> verts. Précédent : **section « 🐛 Bugs repérés » soldée** — purge des `.backup` acceptée
> telle quelle (volume borné, aucun symptôme) et `build.properties` / `src/test/` **volontairement**
> hors de `source..` (les tests ne doivent pas être livrés dans le jar) ; warning de build
> conservé assumé. Précédent : **`lgger` soldé par suppression** — le champ `ILog` de
> `PromptReader` a disparu au profit d'un appel inline `Platform.getLog(...)` au point d'usage.
> Précédent : **test de la convention de prompt** — `ModeTest` parcourt `Mode.values()`
> et vérifie `META-INF/<mode>.user.prompt.md` (résolution par `new File(...)`, `META-INF/` étant
> hors classpath des JUnit) ; garde `is == null` de `readRaw` abandonnée ; `Session` a son
> `equals`/`hashCode` (reste : purge des `.backup`). Précédent : **enum `Tool` trié,
> « Compléter les outils » soldé** — `CopyFile`
> implémenté (`CopyFileTool`, calqué sur `MoveFile`), `FindJavaType` / `FindResource` /
> `ReplaceLines` / `TypeHierarchy` rayés (couverts par les tools existants), `SearchWeb`
> basculé en backlog conditionnel ; commentaires retirés de l'enum.
> Précédent : **chantier « sessions » terminé** — `createNewSession` paresseux,
> menu clic droit Renommer / Supprimer (`HistoryCombo`), `deleteCurrentSession` en soft delete
> (`.json` → `.backup`). Précédent : **`RefreshProject` implémenté** (1ᵉ tool livré en mode Conductor,
> l'utilisateur code, l'IA guide) ; tri acté des entrées commentées de l'enum `Tool` ;
> `ReadConsoleLog` rejeté ; `JdtFinder#findProject` corrigé (garde `exists`/`isOpen`) ;
> relecture du code → nouvelle section « 🐛 Bugs repérés » (sessions orphelines,
> `createNewSession` pollue l'historique, garde manquante dans `HistoryCombo#rename`) ;
> nouvelle section « 🧪 Tests » (suite de l'abandon Tycho).
> Précédent : **4ᵉ mode `Conductor` implémenté** (guide pas à pas, l'utilisateur
> code lui-même) — voir `docs/context/Conductor.md` ; durcissement `GrepFileTool` terminé et validé par plan de test
> T1–T11 (2 sessions, voir `docs/context/GrepFile.md`) ; `AskUser` implémenté (version modale,
> tous modes) ; `BuildProject` implémenté et validé en conditions réelles ; `MarkerFormatter`
> extrait de `ReadProjectProblemsTool` ; `SessionStore` : `TRUNCATE_EXISTING`
> déjà présent (TODO en retard).

---

## 🔜 À faire

### 🔜 Outils à implémenter

- [x] **Compléter les outils** : FAIT — tri acté appliqué à l'enum `Tool` (voir ✅ Résolu) :
  `RefreshProject` et `CopyFile` faits, `FindJavaType` / `FindResource` / `ReplaceLines` /
  `TypeHierarchy` rayés (couvert par les tools existants), `SearchWeb` basculé en backlog
  conditionnel ; commentaires retirés de l'enum.
- [ ] **`AskUser` : rendre le dialog non-bloquant** (backlog différé) : la version actuelle est
  modale (`InputDialog` + `syncExec`, `blockOnOpen=true`) — empêche l'utilisateur de parcourir le
  code pendant la saisie. Tentatives non-bloquantes abandonnées pour l'instant (voir ✅ Résolu).
- [x] **Passe de relecture sur les descriptions des tools** — FAIT : 16 tools relus, harmonisés
  (verbe + effet + quand utiliser, renvois croisés), fausses promesses et défauts corrigés ;
  décisions et leçons dans ✅ Résolu (dont la mention « plan style guide » de `WritePlanTool`,
  soldée sans changement — voir ✅ Résolu).

### 🧪 Tests

- [ ] **Extraire la logique pure de `GrepFileTool`** (suite de l'abandon Tycho) : caps,
  troncature et comptage (`MAX_LINE_LENGTH`, `MAX_FILE_MATCH`, `MAX_RESULT`, entrée de résumé)
  vivent dans la traverse `IResourceVisitor` → non testables hors OSGi (`Platform.getLog`).
  Extraire un `GrepResult` / `MatchTruncator` sans dépendance Eclipse et le tester directement.
  C'est l'alternative actée à Tycho — coût faible, bénéfice immédiat sur le tool le plus
  complexe du bundle.
- [ ] **Tests absents sur les tools récents** : `ReadProjectProblemsTool`, `MarkerReader`,
  `MarkerFormatter`, `Branch` `limit` de `SearchFilesTool`, `RefreshProjectTool`, `AskUserTool`.
  Décision actée : pas de tests dédiés (projet perso, priorité à l'usage réel) — à reconsidérer
  si un de ces tools se montre buggy en usage.

### ✨ Fonctionnalités

- [ ] **Gestion des SKILLS** : mécanisme type « skills » (instructions réutilisables
  chargées à la demande dans le prompt). **Chantier ouvert** : spécification dans
  `docs/context/Skill.md`. **Décisions actées** : `/{PROJECT}/.agentium/skills/<SKILL_NAME>.md`
  (fichier plat, projet uniquement — pas de store utilisateur pour l'instant), format
  markdown + front-matter (`name` / `description` / `when`), activation **agent-driven
  uniquement** (index `<skills>` injecté en permanence, le LLM matche la demande et lit
  le fichier avec `ReadFile` — pas de tool `UseSkill`, pas d'UI), injection dans
  l'enveloppe comme l'`AGENTS.md`. Option différée : forçage manuel `/<SKILL_NAME>`.
  Reste à trancher avant de coder : test de convention, commande `/<SKILL_NAME>` (différée).
  **L'implémentation est codée par l'utilisateur lui-même** (projet perso fait pour le
  plaisir) — l'IA ne fait que spécifier / relire / documenter ; voir le « contrat » dans
  `docs/context/Skill.md` (scan plat, front-matter, garde projet null, jamais de corps
  injecté par le code, `Platform.getLog` inline).
- [ ] **Bouton « Compresser » de `ChatView`** (créé mais non câblé) : compression de
  l'historique pour réduire le nombre de tokens — résumer les vieux tours (ou les
  tool messages verbeux) et remplacer par un résumé, en conservant les instructions
  récentes intactes. Se conçoit maintenant que la persistance existe (compression
  avant/au stockage) ; voir aussi la pref `agentium` éventuelle de seuil de tokens.

### 🏗️ Build & infra

- [ ] **Transformer Agentium en projet Maven Tycho** : migration du build PDE (`.project` /
  `.classpath` / `MANIFEST.MF` avec `Require-Bundle`) vers un build Tycho (`pom.xml` avec
  `packaging eclipse-plugin`, `tycho-maven-plugin`, résolution des dépendances via la target
  platform `.target`). Avantage : build en ligne de commande (`mvn verify`), résolution
  automatique des bundles (dont Mockito pour les tests), et tests unitaires dans un contexte
  géré. **Abandonné previously** faute de connaissance Tycho à l'époque — à reprendre avec
  cette contrainte explicite : le `<clinit>` de `GrepFileTool` appelle `Platform.getLog(...)`
  (hors OSGi → `ExceptionInInitializerError` dans `ToolTest`) ; Tycho permettrait de lancer
  les tests avec un runtime OSGi complet (surefire/failsafe + target platform), ce qui règle
  ce type de problème sans mock. Voir aussi `docs/context/RunTests.md` (leçons).
  **Re-abandonné (2ᵉ essai)** : Tycho ne suit pas les conventions Maven standard
  (`src/main/java`, `<dependencies>`) — le `MANIFEST.MF` fait office de pom et les tests
  exigent un fragment OSGi dédié (`Agentium.test`), coût disproportionné pour le seul
  bénéfice visé (tests hors OSGi). Constats complémentaires : aucune target platform
  `.target` n'existe dans le workspace (à créer de zéro) et le projet exige JavaSE-25
  (Tycho récent + JDK 25 requis). **Alternative retenue** si le besoin réapparaît :
  extraire la logique testable (parsing/troncature de `GrepFileTool`) dans une classe
  pure sans dépendance Eclipse et la tester directement ; sinon `mockStatic` (Mockito 5)
  sur `Platform.getLog(...)`.

### 🧹 Divers — outils & sessions

- [x] **`TRUNCATE_EXISTING` dans `SessionStore#saveCurrentSession`** — DÉJÀ FAIT dans le code
  (ticket en retard, **à basculer en ✅ Résolu** à la prochaine passe de nettoyage).
  **La partie « nom de fichier unique » (`-SSS`) a été REVERTÉE** — ACCEPTÉ TEL QUEL :
  `DATE_FORMAT` reste `yyyy-MM-dd-HH-mm-ss`. Gson sérialise le `Date` **avec les secondes**,
  donc le nom reformaté après rechargement est identique au fichier existant → `TRUNCATE_EXISTING`
  écrase le bon fichier, pas de duplication. Le `-SSS` cassait justement ce round-trip (fichier
  créé en `-453`, `createDate` rechargé sans millisecondes → re-sauvegarde en `-000` → doublon).
  Risque restant, théorique : deux sessions **créées** dans la même seconde marcheraient sur le
  même fichier — probabilité nulle en usage réel (projet perso), aucune action.
- [ ] **Documenter l'inventaire des outils** : `docs/context/Prompt.md` ne contient aucun
  inventaire de tools (il traite de l'architecture des prompts) — ticket reformulé.
  Soit créer une section « Tools disponibles » (par mode, avec `DeleteFile` / `MoveFile` /
  `WritePlan`), soit laisser l'enum `Tool` comme source unique de vérité. À trancher ;
  faible priorité.
- [ ] **Nettoyage résiduels `/Test`** : d'éventuels dossiers vides (`/Test/foo`, `/Test/a`)
  subsistent — pas d'outil de suppression de dossier.

### 🐛 Bugs repérés en relisant le code (non symptomatiques)

- [x] **Purge des `.backup` de `SessionStore`** — ACCEPTÉ TEL QUEL (reste du ticket « sessions
  orphelines », voir ✅ Résolu) : les `.backup` s'accumulent dans `sessions/`, mais le volume est
  borné en pratique (une suppression = un fichier, projet perso) et aucun symptôme observé.
  Pas de purge ni de rotation pour l'instant — à reprendre seulement si le dossier devient
  encombrant.
  *(La moitié « `equals`/`hashCode` de `Session` » est soldée — voir ✅ Résolu.)*
  (Les tickets `createNewSession`, `rename` et le menu clic droit sont passés en ✅ Résolu —
  voir « Persistance de l'historique ».)

- [x] **`build.properties` : `src/test/` absent de `source..`** — ACCEPTÉ TEL QUEL : le warning
  de build est volontaire. `src/test/` ne doit **surtout pas** être ajouté à `source..` — cela
  ferait partie des ressources du bundle et **les tests seraient livrés dans le jar** (et donc
  dans le runtime Eclipse). Le dossier `META-INF/` n'est pas non plus à ajouter pour la même
  raison. `.classpath` declare bien `src/test` en source (output `bin/test`) → les tests
  compilent et tournent sans toucher au contenu livré.

### ℹ️ Micro-détails (optionnel)

- [x] **`WritePlanTool` : `content` vide** — DÉJÀ SOLDÉ (ticket en retard) : le code utilise
  déjà `readRequiredValuedStringParam("content")`, qui lève
  `MissingValueArgumentToolExecutionException` sur une chaîne vide — le `.md` vide n'est donc
  jamais créé. Aucune action.
- [x] **Warnings de build résiduels** — SOLDÉS : plus qu'**un seul** warning de build dans tout le
  projet, `build.properties:1` (`src/test/` absent de `source..`), qui est **volontaire** et ne
  doit pas être corrigé (voir ✅ Résolu). Détail des corrections dans ✅ Résolu — Robustesse &
  nettoyage.

---

## 🎼 Chantiers à spécifier

### 🔮 Intégrations externes — Support MCP

- [ ] **Support MCP (Model Context Protocol)** : évaluer puis intégrer un client MCP pour
  exposer des tools externes à l'agent. Points à spécifier d'abord : transports (stdio /
  HTTP+SSE), où stocker la configuration (pref Eclipse ? `META-INF/` ?), mapping des tools MCP
  ↔ `ITool` / enum `Tool`, rattachement aux `Mode`, et gestion des erreurs / timeouts
  (cohérent avec le backlog HTTP existant). À reconsidérer **après** « Compléter les outils » :
  la valeur du MCP dépend de la couverture des tools natifs.
- **Note** : la norme MCP/JSON Schema penche vers le snake_case ; si MCP est implémenté,
  réviser la décision « camelCase partout » (voir ✅ Résolu — Convention camelCase).

---

## 🟡 Backlog conditionnels

> Ces tickets ne se déclenchent que si un plantage ou un symptôme se reproduit.

### Outils repoussés

- [ ] **`TypeHierarchy`** : couvert en partie par `FindReferences` — à reprendre seulement si
  la navigation de hiérarchie de types devient un besoin récurrent.
- [ ] **`SearchWeb`** : chantier réseau à part (proxy/certificats, sandbox, timeouts) — à
  repousser, à reconsidérer peut-être avec le chantier MCP.

### Robustesse `PromptReader` (si plantage)

- [x] **Garde `is == null` dans `PromptReader#readRaw`** — ABANDONNÉ : `META-INF/` fait partie
  des ressources du bundle, le fichier de prompt existe toujours côté production, et
  `ModeTest#testUrderPromptExists` protège la convention de nommage (voir ✅ Résolu). Pas de
  « ceinture et bretelles » — décision actée.
- [ ] **Garde `Context#getProjectName() == null`** : `line.replace("{PROJECT}", null)` lève une NPE
  et `readFile` construit le chemin `/null/.agentium/AGENTS.md`. Nécessaire si un jour
  `Context#isValued()` est relaxé pour permettre le chat sans projet sélectionné
  (en l'état, `ChatView#runChat` exige un projet → non bloquant).
- [ ] **`.trim()` sur la ligne `{AGENT_MD_CONTENT}`** : le test `"..."equals(line)` est strict ;
  une indentation dans un template casse la substitution silencieusement.

### Confusion de mode (seulement si le symptôme se reproduit)

- [ ] **Balise `[MODE: x]` en tête du system prompt** : divergence dès le token 0 + signal explicite.
- [ ] **Rappel du mode par tour** : réinjecter un `<reminderInstructions>` dans le dernier message
  user de `RequestBuilder#buildUserMessage`.
- [ ] **Log du mode à chaque build** dans `RequestBuilder#build()` (`[RequestBuilder] mode=...
  historySize=...`) pour diagnostic.
- Rappel : le vidage de l'historique au changement de mode reste **REJETÉ** (exigence de
  conservation du contexte). Bonne pratique : nouvelle conversation après changement de mode.

---

## ✅ Résolu

> Journal des décisions et leçons. Les tickets `[x]` sont conservés pour la traçabilité ;
> les analyses détaillées (camelCase, camelCase vs snake_case) ont été condensées —
> le raisonnement complet vit dans l'historique git et `History.md`.

### Outils

- [x] **Passe de relecture des descriptions des tools** — FAIT : les 16 tools (`DESCRIPTION` +
  descriptions de paramètres) relus et harmonisés.
  **Principe retenu : verbe + effet + quand utiliser / ne pas utiliser, avec renvois croisés**
  entre tools qui se recoupent — `SearchFiles` (nommer un fichier) ↔ `GrepFiles` (chercher dans le
  contenu), `WriteFile` (créer) ↔ `EditFile` (modifier), `FindReferences` (Java only → renvoi vers
  `GrepFiles` pour tout le reste).
  **Corrections appliquées** : fausse promesse « every file and line » de `FindReferencesTool`
  (le code retourne des éléments Java, pas fichiers + lignes) réécrite ; paramètre `content` de
  `WriteFileTool` **sans description du tout** → ajoutée ; defaults annoncés sur les paramètres
  optionnels (`startLine` / `endLine` de `ReadFileTool`, `extension` de `GrepFileTool`) ;
  `GrepFileTool` concatène `MAX_RESULT` / `MAX_FILE_MATCH` / `MAX_LINE_LENGTH` dans sa description
  (la promesse ne peut plus diverger du code) ; double espace dans `RunTestsTool#PROJECT_DESCRIPTION`
  corrigé ; `DeleteFileTool` annonce « permanent (no trash), files only » ; `CopyFileTool` /
  `MoveFileTool` annoncent « target path must not already exist » (cohérent avec les
  `ToolExecutionException` réelles) ; forme path harmonisée : « workspace-relative path of the
  file » (`ReadFile`, `WriteFile`, `EditFile`) vs « ... of the file or folder to
  copy/move/delete » (`CopyFile`, `MoveFile`, `DeleteFile`) vs `PATH_DESCRIPTION` (chemins de
  recherche) ; majuscule isolée de `FindReferencesTool#project` corrigée, guillemets simples →
  backticks dans les exemples.
  **Décision actée : pas de constantes partagées dans `ITool`** — les tentatives de factorisation
  (`FILE_PATH_DESCRIPTION` / `RESOURCE_PATH_DESCRIPTION` dans l'interface, avec suffixe verbe en
  concaténation) ont été écartées en cours de route : trop complexes pour le bénéfice. Chaque tool
  porte ses propres descriptions en constantes locales (pattern `DESCRIPTION` déjà existant).
  **Leçon** : la duplication assumée du texte de `PATH_DESCRIPTION` (×3 : `GrepFiles`,
  `SearchFiles`, `ReadProjectProblems`) est acceptable parce que les 3 tools vivent dans le même
  package (recherche globale triviale) — ne pas sur-factoriser un texte court.
  **Mention « plan style guide » de `WritePlanTool` — SOLDÉE SANS CHANGEMENT (option A)** :
  vérification faite que `META-INF/plan.user.prompt.md` définit bien `<plan_style_guide>` (template
  + règles) et le renvoie depuis `<workflow>` (étape 3) et `<writePlanInstructions>` — le LLM a le
  guide dans ses instructions de mode, la description du tool n'est donc pas orphan, c'est un rappel
  au point d'usage (même logique que les `AGENTS.md` rappelés dans les prompts). **Décision actée :**
  ne pas rendre la référence explicite (`<plan_style_guide>` taggé dans la description) — gain
  marginal et risque de divergence silencieuse si le tag du prompt est renommé un jour.

- [x] **`CopyFile`** — FAIT : `CopyFileTool` calqué sur `MoveFileTool` (mêmes paramètres
  `sourcePath` / `targetPath` required, Agent-only) : gardes source inexistante / cible déjà
  existante / copie d'un dossier dans lui-même (`isPrefixOf`), puis `IResource#copy(target,
  true, monitor)` — `force=true` (écrase sans invite ; sans risque vu la garde « cible existe »).
  **Leçon API** : `IResource#copy` a une signature à **3** arguments (`IPath, boolean,
  IProgressMonitor`), pas 4 comme `move` — compiler avant de valider. **Différence avec
  `MoveFile` assumée** : pas d'appel à
  `FileWriter#createParentFolder` — `IResource#copy` crée les dossiers parents de la cible
  nativement ; l'override de `MoveFile` ne servait qu'à `IFile#write` (qui échoue sur un
  parent inexistant).

- [x] **`FindJavaType` / `FindResource` / `ReplaceLines`** — RAYÉS : commentaires retirés de
  l'enum `Tool`, aucune implémentation prévue.
  - `FindJavaType` (type par nom) : couvert par `SearchFiles` (nom de fichier →
    `query=Tool*.java`) + `GrepFiles` (référence dans le contenu).
  - `FindResource` : couvert par `SearchFiles` (seuls `*` / `?` sont supportés, pas de regex).
  - `ReplaceLines` : doublon d'`EditFile` et surtout **plus fragile pour un LLM** — des
    numéros de ligne dérivent dès qu'un edit précédent décale le fichier, alors qu'`EditFile`
    ancre sur du texte exact (et refuse déjà les recouvrements).

- [x] **`ReadConsoleLog`** — REJETÉ : `RunTests` couvre déjà le besoin (verdict + stack
  traces), `ReadProjectProblems` couvre les problèmes de projet, et aucun outil
  d'exécution de script (type bash) n'est prévu. Commentaire `// ReadConsoleLog` retiré
  de l'enum `Tool`.

- [x] **`RefreshProject`** — FAIT et validé en conditions réelles, en mode Conductor
  (l'utilisateur a implémenté, l'IA a guidé — plan `plans/refresh-project-tool-conductor.md`).
  `RefreshProjectTool` (`project` required, tous modes via le défaut d'`ITool#getModes`) :
  résolution via `ParameterReader#retrieveProject`, `refreshLocal(IResource.DEPTH_INFINITE,
  NullProgressMonitor)`, verdict « `Project [X] refreshed.` ».
  **Leçons** : `IProject.FORCE` n'est **pas** un depth — `refreshLocal` n'admet que
  `DEPTH_ZERO` / `DEPTH_ONE` / `DEPTH_INFINITE` (aucun mode FORCE, contrairement à ce que
  laissait croire l'API) ; `root.getProject(name)` ne renvoie **jamais** `null` (handle même
  si le projet n'existe pas) — la vraie garde est `!project.exists()`.
  **Bug au passage corrigé** : `JdtFinder#findProject` construisait une `ToolExecutionException`
  sans `throw` (jamais levée) et ne testait que `== null` — désormais `!project.exists()` et
  `!project.isOpen()` → « does not exist. » / « is closed. », ce qui bénéficie aussi à
  `BuildProject` et `RunTests`. `ToolTest#testToolRequiredParameters` vert (parcours
  `Tool.values()`).

- [x] **`RunTests`** — FAIT : exécute les tests JUnit d'un projet (ou d'une seule classe)
  via l'API de launch Eclipse et retourne un verdict compact. Détail complet (décisions,
  leçons, plan de test R1–R6) : voir `docs/context/RunTests.md`. **Changements** :
  `Require-Bundle` (`org.eclipse.debug.core`, `org.eclipse.jdt.junit.core`,
  `org.eclipse.jdt.launching`) ; `TestRunner` + `TestResults` + `TestResultFormatter`
  (`core/tool/test/`) ; `RunTestsTool` (`project` required, `testClass` optionnel,
  modes Agent/Ask/Conductor) ; `ParameterReader#retrieveTestClass` ; déclaration dans
  l'enum `Tool`. **Décisions actées** : type de launch `org.eclipse.jdt.junit.launchconfig`
  (pas le type PDE, validé empiriquement via un `.launch` généré) ; working copy neuf par
  run (pas de réutilisation de configs existantes) ; attente par `CountDownLatch` +
  `sessionFinished` (`ILaunch` n'a **pas** de `join()`) ; `CONTAINER = "=" + nomDuProjet`
  (validé par test, contrairement au `=Projet/src/test` du `.launch` Eclipse) ; `TEST_KIND`
  détecté par regex sur le classpath résolu + repli `findType` (ambigu en projet plugin :
  les bundles requis embarquent JUnit 3/4/5) ; format de réponse calqué sur
  `BuildProjectTool`/`MarkerFormatter` (verdict + `[FAIL]` + 5 lignes de trace + troncature).
  **Leçons** : `TimeUnit.MILLISECONDS.wait()` ≠ sleep ; les fichiers `.launch` Eclipse sont
  la vérité terrain des attributes ; un `CountDownLatch` de champ n'est plus qu'à 0 après
  le premier run (recréer par run) ; `findType` résout aussi contre les bundles requis.

- [x] **Durcissement `GrepFileTool`** — FAIT et validé par plan de test (T1–T10 dans
  `docs/context/GrepFile.md`) : troncature des lignes (`MAX_LINE_LENGTH = 500`, suffixe
  « N more chars »), cap par fichier (`MAX_FILE_MATCH = 20`, entrée « N more matches in
  this file not shown »), cap global (`MAX_RESULT = 100`, `visit()` renvoie `false` →
  arrêt anticipé de la traversée), skip des binaires/non-texte
  (`IContentTypeManager.findContentTypeFor` + `isKindOf(CT_TEXT)`), filtre extension
  avant sniffing, `getContents(false)` pour le sniffage / `getContents(true)` pour la
  lecture, tolérance aux erreurs de lecture (log + skip), réponse `String.join("\n", …)`
  et « No match found » au lieu de `[]`. Régression trouvée et corrigée pendant les
  tests : NPE quand `findContentTypeFor` retourne `null` (fichiers sans type reconnu) —
  garde `fileType != null` ajoutée. Leçons : Eclipse `ContentType` bat le sniffage
  manuel d'octets ; `getContents(false)` pour le type, `getContents(true)` pour la
  lecture réelle ; l'ordre des filtres compte pour la perf ; **toujours tester la
  traverse « sans filtre d'extension »** (c'est là que le NPE apparaissait).
  **Session de suivi (T11)** : observation cosmétique corrigée — l'entrée « N more matches
  in this file not shown » était absente quand le cap global était atteint en milieu de
  fichier. Fix : compteur `otherMatch` alimenté par tout match non affiché (cap fichier
  **ou** cap global), entrée de résumé toujours émise après la boucle. **Décision actée :
  pas de `break`** dans la boucle de lecture — on finit le fichier courant pour un
  comptage exact (coût borné, `visit()` s'arrête dès le fichier suivant). Leçon de test :
  un seul fichier à 150 matchs n'exerce pas ce cas (cap fichier = 20 déclenche toujours
  avant) ; il faut disperser le token sur plusieurs fichiers pour épuiser le budget global
  en milieu de fichier. Divergence assumée : la réponse peut contenir 101 entrées
  (100 résultats + 1 résumé) alors que `getDescription()` promet « first 100 results » —
  non bloquant, le résumé est informatif. Score final : 10 ✅ / 0 ❌ / T9 sauté (optionnel).
- [x] **`GrepFiles` sur `/` trop lent** — FAIT : `visit()` renvoie `false` dès
  `MAX_RESULT` atteint → la traversée s'arrête tôt au lieu de lire tout le workspace
  (validé sur `query=import, path=/` : retour prompt, ~100 résultats).
- [x] **`AskUser`** — FAIT (version **modale**, backlog différé pour le non-bloquant) : paramètre
  `question` (required). `InputDialog` JFace ouvert via `Display#syncExec` + `AtomicReference`
  (réponse remontée du thread UI), `blockOnOpen=true` (défaut) → la fenêtre bloque tant que
  l'utilisateur ne répond pas ; `syncExec` rend la main au worker après fermeture. Annulation →
  « (user closed the dialog without answering) ». Injecté dans **tous les modes**
  (`getModes()` non redéfini) — à revoir si genant. Leçon : tentatives non-bloquantes
  (`setBlockOnOpen(false)` + `CountDownLatch` + `ShellListener`/`DisposeListener`) abandonnées —
  le listener de fermeture empêchait l'affichage de la fenêtre.
- [x] **`BuildProject`** — FAIT et validé en conditions réelles : paramètre `project` (nom du projet,
  via `ParameterReader#retrieveProject`), build incrémental (`IncrementalProjectBuilder.INCREMENTAL_BUILD`
  + `NullProgressMonitor` — l'appel d'outil tourne déjà hors thread UI, pas de `Job` nécessaire).
  Réponse = tête de verdict (« Build of project X finished with N error(s) ») + markers formatés
  via le formateur partagé (limite 100). Restreint à `Mode.Agent`. Test réel : erreur de compilation
  volontaire détectée avec position exacte, build propre → « 0 error(s) ». Leçon : le build Eclipse
  n'indique **pas** l'échec de compilation par exception — les erreurs vivent dans les markers
  (`MarkerReader#findProblems`), d'où la lecture des markers après build.
- [x] **`MarkerFormatter`** — extrait de `ReadProjectProblemsTool` : formatage partagé des markers
  (sévérité, chemin:ligne, message, troncature « N more problems not shown »), réutilisé par
  `BuildProjectTool`. SRP respectée : `MarkerReader` reste un reader pur, le formatage a sa
  propre responsabilité.
- [x] **`ReadProjectProblems`** — FAIT : lit les markers Eclipse (`IMarker.PROBLEM`,
  profondeur infinie) via `MarkerReader#findProblems`, triés par sévérité **décroissante**
  (ERROR d'abord — indispensable pour que la troncature masque des INFO et non des ERROR),
  puis `LOCATION`, `LINE_NUMBER`, `MESSAGE`. Le formatage de la réponse est dans le tool
  (décision : il dépend des paramètres, le reader reste un reader pur). Paramètres :
  `path` (required, `PATH_DESCRIPTION`) et `limit` (défaut 100, `Math.clamp(1..500)`).
  Troncature signalée par « N more problems not shown » pour éviter qu'un LLM conclude
  à tort « tout est propre ». Limite assumée : reflète le **dernier build**.
- [x] **Borne `limit` de `SearchFilesTool`** — FAIT (conséquence du ticket précédent) :
  la description promettait « max 500 » sans jamais l'appliquer → `Math.clamp(1, 500)`,
  et le `IResourceVisitor` renvoie `false` dès la limite atteinte (arrêt du parcours).
- [x] **`ToolTest#testToolRequiredParameters`** — RÉSOLU : il n'était pas réellement « vert » ;
  le stub `ReadProjectProblemsTool` (`getParameters()` / `getRequiredParameters()` = `null`)
  faisait planter le parcours de `Tool.values()`. Outil implémenté → test de nouveau vert.
  Pas de tests unitaires dédiés (`ReadProjectProblemsTool`, `MarkerReader`, branche `limit`
  de `SearchFilesTool`) — décision actée : projet perso, priorité à l'usage réel.
- [x] **Convention des noms de paramètres des tools (camelCase)** — DÉCISION ACTÉE :
  camelCase partout, `searchText` / `replaceText` (fin du snake_case isolé d'`EditFileTool`).
  Raisonnement : le nom de paramètre du schéma est ce que le LLM *émet*, les descriptions
  ce qu'il *lit* — schéma et descriptions doivent avoir la même forme ; 9 tools sur 10
  étaient déjà en camelCase. Changements appliqués : `EditFileTool#getParameters`,
  `ParameterReader#readEdits`, textes visibles (`DESCRIPTION`, `REPLACE_DESCRIPTION`,
  `OVERLAPPING_EXCEPTION`). Les `SearchReplace` et variables locales gardent
  `search`/`replace` (internes). Note MCP : réviser si le support MCP est implémenté.
  Inventaire complet des clés : voir `TOOLS-PRIORITY.md` / le code.
- [x] **Vérifier l'injection des tools dans la requête** — RÉSOLU : `RequestBuilder#buildTools()`
  vient de `settings.getMode().getTools()` (pas de l'enum `Tool`), donc `DeleteFile` /
  `MoveFile` sont injectés selon le mode. Rien à faire.
- [x] **`ITool#pathToRessource` casse les sous-dossiers** — RÉSOLU et validé en conditions
  réelles après relancement d'Eclipse. Le tool passe par `ParameterReader#readRessourcePath`
  (`root.findMember(new Path(path))` + `ToolExecutionException("Resource not found: ...")`).
  `ITool#pathToRessource` supprimé : plus aucun usage dans les sources.
- [x] **Migrer `SearchFilesTool`** — FAIT : le tool utilise `new ParameterReader(parameters)
  .readRessourcePath("path")` (même approche que `GrepFileTool`). L'anomalie observée
  (recherche `GrepFile`/`SESSION.md` sur `/Agentium` → `[]`) avait la même cause.
- [x] **Supprimer les anciens `META-INF/{ask,agent,plan}.system.prompt.md`** — FAIT :
  obsolètes, non lus depuis l'adaptation de `PromptReader#readSystemPrompt()`
  (system unifié `META-INF/system.prompt.md`).

### Modes

- [x] **Nouveau mode `Conductor` (ex-chantier « Maître d'œuvre »)** — FAIT et testé en
  conditions réelles (autre instance Eclipse). 4ᵉ mode à côté de Ask / Plan / Agent :
  **l'utilisateur implémente, l'IA guide** — usage prévu pour les projets perso où coder est
  le but, donc laisser l'IA écrire ferait perdre l'intérêt du mode. Détail complet (background,
  décisions, plan de test T1–T9) : voir `docs/context/Conductor.md`.
  **Changements** : constante `Conductor` dans `Mode` (label `Conductor`, description
  « Orchestre l'humain comme un agent codeur ») + nouveau `META-INF/conductor.user.prompt.md`.
  Rien d'autre à câbler — `ChatView` (combo depuis `Mode.values()`), `Settings` et
  `RequestBuilder#buildTools()` se pilotent déjà depuis l'enum. Tools disponibles : uniquement
  les tools lecture seule (`AskUser`, `ReadFile`, `GrepFiles`, `SearchFiles`, `ListProject`,
  `FindReferences`, `ReadProjectProblems`), via le `getModes()` par défaut d'`ITool` ; les
  tools d'écriture et `BuildProject` restent Agent-only.
  **Décisions actées** : nom d'enum `Conductor` (`MASTERPIECE` ne rend pas le sens en anglais) ;
  **pas de `WritePlan`** dans ce mode (`Mode.Plan` seul — changement simple plus tard si besoin) ;
  **snippets de code uniquement sur demande explicite** (mode ouvert à « une solution simple à
  une question technique », pas à l'algorithme complet) ; **granularité « cailloux »** — ni grain
  de sable (étapes atomisées) ni rocher (gros bloc flou), une étape = une unité de sens (une
  méthode, une classe, une petite fonctionnalité), recalibrage « plus petit / plus gros » assumé ;
  **rappel des conventions `AGENTS.md`** inclus dans le prompt ; **boucle de suivi** — consigne →
  l'utilisateur implémente → « c'est fait » → **relecture obligatoire** des fichiers concernés →
  retour ciblé → étape suivante ; réponses en français, identifiants en anglais (cf. AGENTS.md).
  **Leçons** : le nom du fichier de prompt est dérivé du nom d'enum (`mode.name().toLowerCase()`
  dans `PromptReader#readUserPrompt`) — tout écart = NPE immédiat, d'où l'attention portée au
  nommage ; l'IA ne sait pas quels fichiers ont bougé entre deux tours, le prompt doit donc
  l'inciter à relire (ou à demander) plutôt que de supposer.

### Persistance de l'historique / reprise de session

Détail complet, décisions et validation en conditions réelles : voir `docs/context/History.md`.

- [x] **Chantier « sessions » (3 tickets corrélés)** — FAIT et validé en conditions réelles :
  1. **`SessionStore#createNewSession` paresseux** — `session = null` sans appel à
     `getCurrentSession()` ; `sessions.add(session)` déplacé dans `saveCurrentSession()` → un
     clic « New Session » ne pollue plus l'historique avec une entrée vide « UNAMED », et le
     set ne contient plus que des sessions sauvegardées.
  2. **`HistoryCombo#rename` garde la session** — `getCurrentSession()` capturé dans une
     variable locale avant l'`InputDialog`.
  3. **Menu clic droit Renommer / Supprimer** (`Icons.PENCIL` / `Icons.WASTEBASKET`) +
     `SessionStore#deleteCurrentSession` en **soft delete** : le `.json` est renommé en
     `.backup` (pas de perte de données irréversible), retiré du set, `session = null`.
     **Leçon UI (coûteuse)** : `setMenu(menu)` seul ouvre le menu aussi sur le dropdown du
     combo ; le correctif validé est `MenuDetectListener` + ouverture manuelle avec conversion
     des repères — **`MenuDetectEvent#x/y` sont en coordonnées écran**, `Combo#getBounds()` est
     relatif au parent, donc la garde correcte est
     `combo.getParent().toControl(event.x, event.y)` comparé à `getBounds()`, puis
     `menu.setLocation(new Point(event.x, event.y))` + `menu.setVisible(true)`.
     `Combo` n'expose pas d'`isDroppedDown()`, et les API inventées en cours de route
     (`MenuFilter`, `toDisplay` sur le combo) n'existent pas — toujours vérifier par
     l'auto-complétion avant de proposer du code SWT.
     Reste ouvert : purge des `.backup` (voir 🐛 Bugs repérés).
- [x] **Sauvegarde / rechargement des sessions** — FAIT : un fichier JSON par session dans
  `Platform.getStateLocation(bundle)/sessions/`, sauvegarde en fin de génération (`DONE`),
  `SessionStore` (init, create, load, save), `RequestBuilder` construit depuis `session.messages()`.
  **Leçon (fix `-SSS` reverté)** : le nom de fichier doit être **stable entre deux sauvegardes**
  d'une même session — or le round-trip Gson ne conserve le `Date` qu'au format sérialisé
  (secondes, pas de millisecondes). Ajouter `-SSS` au `SimpleDateFormat` **cassait** ce round-trip
  (fichier créé avec `-SSS`, nom reformaté après rechargement sans → doublon). Reverté : format
  aux secondes, round-trip cohérent, `TRUNCATE_EXISTING` écrase le bon fichier. Voir « 🧹 Divers ».
- [x] **Combo « Historique » dans `ChatView`** — FAIT : `HistoryCombo` (largeur fixe via
  `GridData#widthHint`, liste des 20 dernières sessions, sélection → `loadSession` + replay).
- [x] **Renommage de session** — FAIT : clic droit sur le Combo → `InputDialog` JFace avec
  validator (non vide, max 50), `setTitle` + `saveCurrentSession`.
- [x] **Boutons « Compresser » et « Historique » de `ChatView`** — « Historique » câblé
  via `HistoryCombo` ; `reset()` sur New Session ; « Compresser » promu en fonctionnalité (voir ✨).

### HTTP (`LlmClient` / `HttpUrlConnectionBuilder`)

- [x] **`Settings#getMaxRetries()`** — FAIT : **supprimé** (jamais utilisé, aucun retry
  implémenté). Si des retries sont un jour voulus, réintroduire le setting avec la stratégie
  (quoi retryer, backoff, idempotence).
- [x] **`System.out.println(reqStr)` de debug** — FAIT : **retiré** de `LlmClient#stream` ;
  décision actée de ne pas introduire de logger pour ça. Rappel : le logging Eclipse se fait
  via `ILog` / `Platform.getLog(bundle)` (déjà en place dans `PromptReader`).
- [x] **`Math.max(1, timeout)` dans `HttpUrlConnectionBuilder#open`** — FAIT : comportement
  documenté tel quel (0 / non saisi → 1 ms, et non « pas de timeout »).

### Incident « erreur silencieuse » SSE (voir `SESSION.md`)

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

### Robustesse & nettoyage

- [x] **Le fallback « No AGENTS.md found » masquait les vraies erreurs** — FAIT :
  `readFile` loggue désormais l'`IOException`/`CoreException` via `ILog` (`Platform.getLog(...)`)
  avant de retourner le fallback.

- [x] **`PromptReader` : champ `lgger`** (typo) — SOLDÉ par **suppression** : le champ a
  disparu, le logger est appelé en ligne (`Platform.getLog(PromptReader.class).warn(...)` dans
  `readFile`). Aucune occurrence de `lgger` dans `src/`.
  **Décision actée : ne pas réintroduire de champ `static final ILog log`.** La cohérence avec
  les autres classes du bundle est volontairement abandonnée ici : un champ de logger est
  résolu à l'initialisation de la classe et **empêche d'écrire un test unitaire** sur
  `PromptReader` — c'est le piège déjà encounteré avec le `<clinit>` de `GrepFileTool` (cf.
  ticket Tycho). L'appel inline ne s'exécute que dans le `catch`, donc le reste de la classe
  reste testable. **Leçon générale** : ne pas extraire de champ `ILog static final` dans un
  bundle E4 si la classe doit rester testable hors OSGi ; appeler `Platform.getLog(...)` au
  point d'usage.

- [x] **`PromptReader#readUserPrompt` : test de la convention de nommage** — FAIT :
  `ModeTest#testUrderPromptExists` (`src/test/agentium/core/mode/`) parcourt `Mode.values()` et
  vérifie la présence de `META-INF/<mode>.user.prompt.md`. La dépendance implicite
  `mode.name().toLowerCase()` ↔ nom de fichier est désormais protégée : tout nouveau mode mal
  nommé fait échouer le test au lieu d'une NPE en session réelle.
  **Chemin de résolution retenu : `new File("META-INF/...")`, pas le classpath.** Le dossier
  `META-INF/` est à la racine du projet et donc **hors classpath** des JUnit (`src/main` et
  `src/test` sont les seules sources) ; `getResourceAsStream` comme
  `PromptReader.class.getResource("/META-INF/...")` renvoient `null`. Le chemin relatif
  fonctionne parce que le runner JUnit Eclipse a la racine du projet comme working directory.
  **Décision actée : pas de garde `is == null` dans `readRaw`** — `META-INF/` fait partie des
  ressources du bundle, le fichier existe toujours côté production ; le test suffit et le
  ticket « garde `is == null` » du backlog conditionnel est abandonné pour la même raison.

- [x] **`Session` : `equals` / `hashCode`** — FAIT (implémentés avec le soft delete) :
  `hashCode` sur `createDate`, `equals` par égalité de hash → le `HashSet` de `SessionStore`
  déduplique réellement. La purge des `.backup` est acceptée telle quelle (voir 🐛 Bugs repérés).

- [x] **`build.properties` : `src/test/` hors de `source..`** — DÉCISION ACTÉE : le warning de
  build est **volontaire et assumé**. Ajouter `src/test/` à `source..` le ferait entrer dans les
  ressources du bundle → **les tests seraient livrés dans le jar** et dans le runtime Eclipse.
  Même raisonnement pour tout autre dossier non livré. `.classpath` déclare déjà `src/test` en
  source avec `output="bin/test"`, donc les tests compilent et s'exécutent sans que le contenu
  livré change — c'est exactement la séparation production / test qu'on veut. **Ne pas « corriger »
  ce warning.**

- [x] **Nettoyage `plugin.xml` + `build.properties`** — FAIT : la view sample
  `agentium.views.SampleView` (référencée mais inexistante → warning permanent `plugin.xml:31`)
  a été retirée ; il ne reste que `ChatView`, la seule view réellement utilisée. Au passage,
  `contexts.xml` était listé dans `bin.includes` alors que le fichier n'existe pas dans le
  workspace (warning `build.properties:7`, apparu **après** le nettoyage du `plugin.xml`) →
  retiré de la liste. **Leçon** : nettoyer un warning en découvre un autre — `bin.includes`
  peut référencer des fichiers déjà supprimés ; vérifier que chaque entrée correspond à un
  fichier présent. Warnings restants après nettoyage : `src/test/` hors `source..` (volontaire),
  unchecked cast `ToolExecutionException:43`, lambda `ChatView:162/172`, champs
  `FakeHttpURLConnection`, constructeur déprécié `URL(String)` — tous soldés ensuite (ticket
  suivant).

- [x] **Warnings de build résiduels** — SOLDÉS, il ne reste que `build.properties:1` (volontaire).
  - **`HttpUrlConnectionBuilder` : `URL(String)` déprécié (Java 20+)** → remplacé par
    `new URI(url).toURL()`. **Vérifié non cassant avant commit** : la signature
    `open(String) throws IOException, URISyntaxException` était **déjà** en place (l'ancien
    `new URL(String)` levait `MalformedURLException`, un `IOException`), donc aucun appelant à
    adapter (`LlmClient#openConnection`, `ChatService#listModels`, `ChatView`). Sémantique
    légèrement plus stricte (une URL invalide au sens URI lève `URISyntaxException`).
    **Leçon** : un changement d'API dépréciée peut casser la **compilation des tests** sans
    casser le code de production — ici `LlmClientStreamTest` n'avait pas `URISyntaxException`
    dans ses `throws` (le 3ᵉ test passait parce qu'il passait par un lambda `assertThrows`,
    qui absorbe l'exception). Erreur obtenue : `java.lang.Error: Unresolved compilation
    problem` au run, pas un échec d'assertion — à ne pas confondre avec un test rouge logique.
  - **`ToolExecutionException#received`** : `@SuppressWarnings("unchecked")` sur la méthode —
    le cast `(Map<String, Object>) map` est inoffensif (le `instanceof Map map` garantit la
    présence d'entrées, et la méthode ne fait que lire les clés/valeurs en `String`/`Object`).
  - **`ChatView` lambda `ModifyEvent e`** : `@SuppressWarnings("unused")` **au paramètre**. Le
    paramètre est **impossible** à retirer — `ModifyListener#modify(ModifyEvent)` a cette
    signature, le lambda ne compilerait plus. Le underscore n'existe pas pour les lambda en
    Java. Décision : annoter plutôt que changer le comportement (réagir seulement sur
    `e.detail == SWT.MODIFY` serait un changement fonctionnel, pas une purification).
  - **`FakeHttpURLConnection`** : champs `lineCount` / `maxLines` (jamais lus ni écrits)
    retirés — restes d'une intention de simulation de coupure de flux jamais câblée ; `lines`
    et `responseCode` (utilisés) sont conservés.
  **Résultat** : build 0 erreur et **1 seul warning** (`build.properties:1`, volontaire) ;
  `RunTests` 42/42 verts.
