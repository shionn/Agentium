# Contexte de session — outils fichiers (DeleteFile / MoveFile)

> Fichier de passation de contexte : résumé de l'état du projet après la session
> d'ajout des outils `DeleteFile` et `MoveFile`, puis la session de tests qui a suivi,
> puis l'incident timeout HTTP (voir section 🌐 ci-dessous).
> À relire avant de reprendre le travail. Dates : 2026-07-21 (implémentation),
> puis session de re-test (voir section 🧪 ci-dessous).

## 📦 État du projet

Agentium est un plugin Eclipse (E4, Bndtools) : agent IA dans l'éditeur, avec
modes **Ask / Agent / Plan**, prompts dans `META-INF/` (`system.prompt.md` unifié +
`{mode}.user.prompt.md`), outils déclarés dans l'enum `Tool`
(`src/main/agentium/core/tool/Tool.java`).

Outils implémentés (enum `Tool`) : `DeleteFile`, `EditFile`, `FindReferences`,
`GrepFiles`, `ListProject`, `MoveFile`, `ReadFile`, `SearchFiles`, `WriteFile`, `WritePlan`.
Candidats commentés dans l'enum : `AskUser`, `BuildProject`, `CopyFile`, `FindJavaType`,
`FindResource`, `ReadConsoleLog`, `ReadProjectProblems`, `ReplaceLines`, `RefreshProject`,
`RunTests`, `SearchWeb`.

## ✅ Travail de la session

1. **`docs/context/TODO.md`** : l'item « supprimer les anciens system prompts » marqué FAIT
   (les `META-INF/{ask,agent,plan}.system.prompt.md` n'existent plus).
2. **`DeleteFileTool`** (`core/tool/DeleteFileTool.java`) : nouveau outil, mode Agent seul.
   Suppression via `IFile.delete(true, true, monitor)`. Erreurs levées via
   `ToolExecutionException` (fichier inexistant). Enregistré dans l'enum `Tool`.
3. **Conventions de la session** : les erreurs des outils sont levées en
   `ToolExecutionException` (plus de multi-return de messages d'erreur — préférence
   utilisateur : exception pour les erreurs, return uniquement pour le succès).
4. **`MoveFileTool`** (`core/tool/MoveFileTool.java`) : nouveau outil « move or rename »,
   mode Agent seul, supporte fichiers **et** dossiers.
   - Lecture des paths via `root.findMember(String)` (renvoie `null` si absent —
     surtout pas `.exists()` sur le résultat, NPE).
   - Garde : target existant ⇒ `ToolExecutionException`.
   - Création des dossiers parents via `FileWriter#createParentFolder(root.getFile(path))`
     (le handle `IFile` sert de proxy, `getParent()` fonctionne même si la cible est un dossier).
   - Déplacement via `IResource.move(IPath, true, monitor)`.
   - Paramètres : `sourcePath` / `targetPath` (convention suffixe `Path` comme `filePath`).
   - Enregistré dans l'enum `Tool`.
5. **Tests manuels `MoveFileTool` (session suivante, via chat Agent)** — checklist mise à jour :
   - ✅ Move inter-projets `/Test/truc.txt` → `/Agentium/truc.txt` : OK, `IResource.move` n'a pas bloqué.
   - ✅ Retour inter-projet vers dossier **inexistant** `/Agentium/truc.txt` → `/Test/foo/bar/truc.txt` :
     `createParentFolder` crée bien `foo/` et `bar/`.
   - ✅ Déplacement de **dossier entier** `/Test/foo` → `/Test/src/foo` : contenu intact (`src/foo/bar/truc.txt`).
   - ✅ Target existant descendant `/Test/src/foo` → `/Test/src/foo/bar` : garde
     « Target [...] already exists. » déclenchée proprement.
   - ⚠️ Dossier dans son propre descendant (`/Test/src/foo` → `/Test/src/foo/deep`) :
     Eclipse lève `assertion failed: Cannot move ... Destination should not be under source's hierarchy.`
     — message brut remonté au LLM, pas acceptable.
6. **Correctif `MoveFileTool` — folder-into-descendant (APPLIQUÉ ET VALIDÉ par re-test)** :
   - Garde explicite : `source.getType() == IResource.FOLDER && sourcePath.isPrefixOf(targetPath)`
     ⇒ `ToolExecutionException("Cannot move folder [...] into itself or one of its descendants.")`.
   - `source.move()` wrappé dans try/catch `CoreException` ⇒ `ToolExecutionException("Move failed: " + ...)`.
   - ⚠️ Leçon API : `org.eclipse.core.runtime.Path` n'a **pas** de `startsWith` (confusion avec
     `java.nio.file.Path` de la JDK) — la bonne méthode est `IPath#isPrefixOf(IPath)`
     (sens : `this` est préfixe de l'argument ⇒ `sourcePath.isPrefixOf(targetPath)`).
   - Paths lus en objets `Path` (`sourcePath`/`targetPath`) passés à `findMember`, `move`, etc.
7. **Suite des tests manuels (même session, chat Agent)** :
   - ✅ **Déplacement + rename simultanés** `/Test/src/foo/bar/truc.txt` → `/Test/bidon.txt` :
     OK en une opération, contenu intact. `IResource.move` gère nativement le rename ;
     les dossiers d'origine vides ne sont pas nettoyés (`foo/` et `bar/` restent vides).
   - ✅ **Source inexistante** `/Test/src/foo/bar/inexistant.txt` → `/Test/clone.txt` :
     message propre « Source [...] does not exist. », pas de NPE, aucun effet de bord.
   - ✅ **`DeleteFileTool` fichier existant** `/Test/to-delete.txt` :
     supprimé, message « File [...] deleted. ».
   - ✅ **`DeleteFileTool` fichier inexistant** (même path relancé) :
     message propre « File [...] does not exist. » via `ToolExecutionException`.
8. **Coquille syntaxe corrigée** : un `$` traînant en fin de ligne sur l'affectation de
   `targetPath` (artefact de copier-coller) — supprimé. `MoveFileTool.java` est propre.

## 🧪 Session de re-test (chat Agent) — RÉSULTATS

Re-test complet via le chat en mode Agent, projet `/Test` :

| # | Test | Résultat |
|---|------|----------|
| 1 | Dossier dans son propre descendant `/Test/foo` → `/Test/foo/deep` | ✅ Garde `isPrefixOf` OK : « Cannot move folder [/Test/foo] into itself or one of its descendants. » — plus d'assertion Eclipse brute |
| 2 | Move vers sous-dossier existant `/Test/bidon.txt` → `/Test/foo/bar/bidon.txt` | ✅ Contenu intact (`42²`) |
| 3 | Source inexistante `/Test/inexistant.txt` | ✅ « Source [...] does not exist. », pas de NPE |
| 4 | Target existant (→ `/Test/src/module-info.java`) | ✅ « Target [...] already exists. » |
| 5 | Dossier parent inexistant → `/Test/a/b/c/bidon.txt` | ✅ `createParentFolder` crée bien `a/`, `b/`, `c/` |
| 6 | `DeleteFileTool` sur les résidus (`bidon.txt`, `truc.txt`) | ✅ Suppression propre |

**Conclusion : le correctif du point 6 est validé ; tous les cas `MoveFileTool` / `DeleteFileTool` passent.**

Nettoyage effectué : `/Test` ne contient plus que ses fichiers d'origine
(`.classpath`, `.project`, `.settings/`, `src/module-info.java`). D'éventuels dossiers
vides (`/Test/foo`, `/Test/a`) peuvent subsister — pas d'outil de suppression de dossier.

Reste à vérifier hors outils : compilation Eclipse et `ToolTest#testToolRequiredParameters`
(lecture du code faite, cohérent — devrait passer).

## 🌐 Incident timeout HTTP (SSE) — diagnostic en cours

**Symptôme** : coupure de connexion côté serveur (llama.cpp) à ~30 s de prompt processing
(log `srv operator(): http client error: Failed to read connection` + `cancel task`),
sans aucune trace côté client (UI muette).

**Diagnostic** :
- Pendant le prompt processing (~36k tokens, ~31 s ici), llama.cpp n'envoie **aucun
  événement SSE** avant le premier token → le `BufferedReader.readLine()` du client bloque.
- Hypothèse retenue (utilisateur) : l'ancienne valeur de `agentium.readTimeoutMs` dans le
  store Eclipse était **30000** (et non les 360000 voulus — la préférence n'a peut-être
  jamais reçu de Apply/OK, ou instance obsolète). Le `SocketTimeoutException` tombe à 30 s
  de silence socket → coupure. Timing du log serveur = parfaitement cohérent.
- **Vérifions au relancement** : Fenêtre > Préférences > Agentium → « Timeout de lecture (ms) »
  doit valoir 360000 ; refaire le même prompt long et vérifier que la coupure disparaît.
- Wiring vérifié côté code : `AgentiumPreferencePage` et `Settings` utilisent bien le même
  store (`ConfigurationScope.INSTANCE`, fichier `agentium`) — pas de décalage de scope.

**Bug réel révélé (indépendant du timeout) — exception avalée dans `LlmClient#stream`** :
```java
} catch (Exception e) {
    e.printStackTrace();   // ← SocketTimeoutException avalée : stream() retourne une réponse partielle, UI muette
}
```
C'est pour ça que la coupure est « silencieuse » : `ChatService` empile la réponse partielle
dans l'historique, `ChatView` n'affiche aucune erreur (le `printStackTrace` part dans l'
Error Log Eclipse, pas dans la conversation).

**Correctif proposé (pas encore appliqué)** : remonter l'exception pour que `runChat`
fasse `conversation.postError(ex)` :
```java
} catch (Exception e) {
    throw new IOException("SSE stream interrupted: " + e.getMessage(), e);
} finally {
    currentConnection = null;
}
```

## ⏳ À faire IMMÉDIATEMENT (tests manuels dans Eclipse)

Lancer Eclipse (runtime E4) et tester `MoveFileTool` via le chat en mode Agent :

- [x] **0. Corriger la compilation de `MoveFileTool`** — coquille `$` supprimée (point 8) ;
     compilation à confirmer au prochain lancement d'Eclipse.
- [x] Rename simple d'un fichier — couvert par le test « déplacement + rename » (`/Test/bidon.txt`).
- [x] Déplacement dans un sous-dossier existant (couvert par le test dossier entier).
- [x] Déplacement vers un dossier parent **inexistant** (teste `createParentFolder`) — `/Test/foo/bar/truc.txt`.
- [x] Déplacement d'un **dossier** entier (contenu + children) — `/Test/foo` → `/Test/src/foo`.
- [x] Source inexistante ⇒ message « Source [...] does not exist. » propre (pas de NPE).
- [x] Target existant ⇒ message « Target [...] already exists. » (`/Test/src/foo` → `/Test/src/foo/bar`).
- [x] **Move inter-projets** (`/ProjA/x` → `/ProjB/y`) : OK, pas de rejet — Test ⇄ Agentium.
- [x] **Dossier déplacé dans son propre descendant** : RE-TESTÉ — garde `isPrefixOf` OK,
     message propre « Cannot move folder [/Test/foo] into itself or one of its descendants. ».
- [x] `DeleteFileTool` : fichier existant supprimé + fichier inexistant ⇒ message propre.
- [ ] `ToolTest#testToolRequiredParameters` toujours vert (parcourt `Tool.values()`).
- [ ] **Incident timeout** : relancer Eclipse, vérifier `agentium.readTimeoutMs` = 360000 dans
     les préférences, refaire un prompt long et confirmer que la coupure à 30 s disparaît.
- [ ] **Appliquer le correctif « exception avalée »** dans `LlmClient#stream` (voir section 🌐)
     puis re-tester un timeout volontaire (ex. readTimeout = 5000) pour vérifier que l'erreur
     s'affiche dans la conversation au lieu d'être silencieuse.

Nettoyage : résidus `/Test/bidon.txt`, `/Test/src/foo/bar/` supprimés/déplacés puis re-nettoyés
session suivante (tests regénérés et supprimés). Seuls des dossiers vides (`/Test/foo`, `/Test/a`)
peuvent subsister — pas d'outil de suppression de dossier.

## 🔜 Suites probables (backlog discuté, non implémenté)

- **`ReadProjectProblems`** : conseiller prioritaire — lire les markers/problèmes Eclipse
  pour que l'agent auto-vérifie sa compilation après `EditFile`.
- Mettre à jour `docs/context/Prompt.md` (inventaire des outils) avec `DeleteFile` / `MoveFile`.
- Vérifier comment les tools sont injectés dans la requête (`RequestBuilder` ?) : si la
  liste vient de l'enum `Tool`, rien à faire ; sinon les nouveaux outils sont invisibles
  pour le LLM.
- Backlog existant : voir `docs/context/TODO.md` (garde `is == null` dans `PromptReader`,
  `getMaxRetries()` non câblé, boutons Compresser/Historique de `ChatView` non câblés, etc.).

## 📐 Rappels de conventions

- Code, commentaires, identifiants, docs de code : **anglais**. Conversations avec l'utilisateur : **français**.
- Paths des outils : toujours workspace-relative (`/Project/subfolder/file.ext`), lus via
  `ParameterReader`.
- Erreurs d'outils : `throw new ToolExecutionException("...")` ; return = message de succès uniquement.
- Chaque nouveau outil : classe dans `core/tool/` + enregistrement dans l'enum `Tool` +
  `getModes()` restrictif (Agent pour toute écriture destructive).
