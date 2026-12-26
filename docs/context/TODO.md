# TODO — Points en suspens

> Complément de `Prompt.md` : liste des points restants, par priorité.
> Le système fonctionne en l'état — rien de bloquant.
> Dernière mise à jour : correctif `GrepFileTool` validé en conditions réelles après relancement
> d'Eclipse (tests sur `/`, sous-dossiers, filtre extension, chemin inexistant → tous OK).
> `SearchFilesTool` migré et `ITool#pathToRessource` supprimé — plus aucun usage restant.

## ✅ Nettoyage immédiat

- [x] **Supprimer les anciens `META-INF/{ask,agent,plan}.system.prompt.md`** — FAIT
  Obsolètes, non lus depuis l'adaptation de `PromptReader#readSystemPrompt()` (system unifié
  `META-INF/system.prompt.md`). Les fichiers ont bien été supprimés.

## 🟡 Backlog — robustesse `PromptReader` (se déclenche si un plantage survient)

- [ ] **Garde `is == null` dans `PromptReader#readRaw`** : NPE si un fichier de prompt manque
  dans `META-INF/` (le `BufferedReader` plante sur un `InputStream` null).
- [ ] **Garde `Context#getProjectName() == null`** : `line.replace("{PROJECT}", null)` lève une NPE
  et `readFile` construit le chemin `/null/.agentium/AGENTS.md`. Nécessaire si un jour
  `Context#isValued()` est relaxé pour permettre le chat sans projet sélectionné
  (en l'état, `ChatView#runChat` exige un projet → non bloquant).
- [ ] **`.trim()` sur la ligne `{AGENT_MD_CONTENT}`** : le test `"..."equals(line)` est strict ;
  une indentation dans un template casse la substitution silencieusement.
- [ ] **Le fallback "No AGENTS.md found" masque les vraies erreurs** : IOException/CoreException
  sont avalées dans `readFile` — logger l'erreur réelle.

## ✅ RÉSOLU — incident « erreur silencieuse » SSE (voir `SESSION.md`)

- [x] **Correctif « exception avalée » dans `LlmClient#stream`** — FAIT et validé en
     conditions réelles (l'erreur s'est affichée dans la conversation au lieu d'être muette).
- [x] **Cause racine identifiée et corrigée** : ce n'était PAS un timeout socket —
     llama.cpp envoie des lignes keep-alive SSE (`:`) pendant le prompt processing ;
     `SseParser` levait `IOException("invalide data <:>")`. Correctif : skip des lignes
     commentaire dans `SseReader` + `SseParser#isComment`, tests de régression
     `SseReaderTest` / `SseParserTest#testIsComment_keepAliveLine`.
- [x] **Nouveau `SESSION.md`** créé (remplace l'ancien, fusionné dans `TODO.md`).
- [ ] **Vérifier `agentium.readTimeoutMs` = 360000** dans les préférences Eclipse au
     relancement (plus urgents : la cause racine était le keep-alive, pas le timeout —
     mais garder la valeur haute reste une bonne pratique).

## 🟡 À vérifier — outils fichiers

- [ ] **`ToolTest#testToolRequiredParameters`** toujours vert (parcourt `Tool.values()`,
     code relu et cohérent — confirmer à l'exécution).
- [ ] **Vérifier l'injection des tools dans la requête** (`RequestBuilder` ?) : si la liste
     vient de l'enum `Tool`, rien à faire ; sinon `DeleteFile` / `MoveFile` sont invisibles
     pour le LLM.
- [ ] **Mettre à jour `docs/context/Prompt.md`** (inventaire des outils) avec
     `DeleteFile` / `MoveFile`.
- [ ] **Nettoyage résiduels `/Test`** : d'éventuels dossiers vides (`/Test/foo`, `/Test/a`)
     subsistent — pas d'outil de suppression de dossier.

## 🐛 Bugs — `GrepFiles` / `SearchFiles`

- [x] **`ITool#pathToRessource` casse les sous-dossiers** — RÉSOLU et validé en conditions
     réelles après relancement d'Eclipse. Le tool passe par `ParameterReader#readRessourcePath`
     (`root.findMember(new Path(path))` + `ToolExecutionException("Resource not found: ...").
     Vérifié dans le source et testé sur le plugin en cours d'exécution (ancien code compilé) :
     recherche sur `/`, `/Agentium` et sous-dossiers → résultats corrects.
     Re-test effectué après relancement d'Eclipse (plugin rechargé) : recherche sur `/`,
     `/Agentium`, sous-dossiers (`tool/`, `parameter/`), filtre extension (`md`) → résultats
     corrects ; chemin inexistant → erreur propre `Resource not found:` (garde null OK).
     `ITool#pathToRessource` a été supprimé : plus aucun usage dans les sources.
- [x] **Migrer `SearchFilesTool`** — FAIT : le tool utilise déjà
     `new ParameterReader(parameters).readRessourcePath("path")` (même approche que `GrepFileTool`).
     `ITool#pathToRessource` supprimé ; vérifié par recherche globale : plus aucune occurrence
     dans les sources (seules mentions restantes dans `docs/` et les JSON d'historique).
     L'anomalie observée (recherche `GrepFile`/`SESSION.md` sur `/Agentium` → `[]` alors que
     le fichier existe) était la même cause ; corrigée par la migration.
- [ ] **Durcissement `GrepFileTool`** : tronquer les lignes trop longues (JS minifié = lignes géantes),
     cap de résultats par fichier, skipper les binaires, éviter le `results.toString()` mono-chaîne géant.

## 🟡 Backlog — HTTP (`LlmClient` / `HttpUrlConnectionBuilder`)

- [ ] **Câbler ou supprimer `Settings#getMaxRetries()`** : existe (défaut 2) mais jamais utilisé
  par `LlmClient` — aucun retry n'est implémenté.
- [ ] **Remplacer le `System.out.println(reqStr)` de debug** dans `LlmClient#stream` par un logger
  avant stabilisation (utile temporairement pour les comparaisons de tokens vs logs llama.cpp).
- [ ] **Documenter ou corriger le `Math.max(1, timeout)`** de `HttpUrlConnectionBuilder#open` :
  une valeur 0/pas saisie devient 1 ms (et non "pas de timeout") — comportement surprenant.

## 🟢 Backlog — confusion de mode (seulement si le symptôme se reproduit)

- [ ] **Balise `[MODE: x]` en tête du system prompt** : divergence dès le token 0 + signal explicite.
- [ ] **Rappel du mode par tour** : réinjecter un `<reminderInstructions>` dans le dernier message
  user de `RequestBuilder#buildUserMessage`.
- [ ] **Log du mode à chaque build** dans `RequestBuilder#build()` (`[RequestBuilder] mode=...
  historySize=...`) pour diagnostic.
- Rappel : le vidage de l'historique au changement de mode reste **REJETÉ** (exigence de
  conservation du contexte). Bonne pratique : nouvelle conversation après changement de mode.

## 🔜 Backlog — outils à implémenter

- [ ] **`ReadProjectProblems`** : conseiller prioritaire — lire les markers/problèmes
     Eclipse pour que l'agent auto-vérifie sa compilation après `EditFile`.

## ✨ Fonctionnalités — demandées par l'utilisateur

- [ ] **Gestion des SKILLS** : mécanisme type « skills » (instructions réutilisables
     chargées à la demande dans le prompt, ex. fichiers `skills/*.md` scopés projet ou
     utilisateur, sélection par l'agent ou l'utilisateur). À spécifier d'abord :
     emplacement des skills (`.agentium/skills/` ? store Eclipse ?), format, mode
     d'activation (auto par correspondance, explicite via commande, ou injection
     systématique), interaction avec le system prompt unifié `META-INF/system.prompt.md`.
- [ ] **Persistance de l'historique / reprise de session** : sauvegarder l'historique
     de conversation pour pouvoir la reprendre après fermeture d'Eclipse. Points à
     trancher : format de stockage (JSON dans le workspace ? store Eclipse ? fichier
     par session ?), portée (par projet ?), que faire des tool messages (les paths
     peuvent avoir bougé), et lien avec les boutons « Historique » / « Compresser »
     de `ChatView` déjà créés mais non câblés (voir micro-détails).
     Note : l'historique actuel (`History`) est purement mémoire — un `clearHistory()`
     le vide définitivement.
- [ ] **Bouton « Compresser » de `ChatView`** (créé mais non câblé) : compression de
     l'historique pour réduire le nombre de tokens — résumer les vieux tours (ou les
     tool messages verbeux) et remplacer par un résumé, en conservant les instructions
     récentes intactes. À concevoir avec la persistance de l'historique (compression
     avant/au stockage) et la pref `agentium` éventuelle de seuil de tokens.

## ℹ️ Micro-détails (optionnel)

- [ ] **`WritePlanTool` : `content` vide accepté** (crée un `.md` vide) — passer par
  `readRequiredValuedStringParam("content")` si on veut être strict.
- [ ] **Boutons « Compresser » et « Historique » de `ChatView`** : promus en
     fonctionnalités — voir section « ✨ Fonctionnalités ».
- [ ] **`GrepFiles` sur `/` trop lent** : la traversée complète du workspace lit chaque fichier
  ligne à ligne (voir section « 🐛 Bugs — `GrepFiles` / `SearchFiles` »).
