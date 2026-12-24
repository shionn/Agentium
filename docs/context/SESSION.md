# Contexte de session — outils fichiers (DeleteFile / MoveFile)

> Fichier de passation de contexte : résumé de l'état du projet après la session
> d'ajout des outils `DeleteFile` et `MoveFile`. À relire avant de reprendre le travail.
> Date : 2026-07-21.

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
6. **Correctif `MoveFileTool` — folder-into-descendant (APPLIQUÉ, en attente de re-test)** :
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
- [ ] **Dossier déplacé dans son propre descendant** : erreur Eclipse brute constatée ;
     garde `isPrefixOf` en place (point 6) — À RE-TESTER : message attendu
     « Cannot move folder [...] into itself or one of its descendants. ».
- [x] `DeleteFileTool` : fichier existant supprimé + fichier inexistant ⇒ message propre.
- [ ] `ToolTest#testToolRequiredParameters` toujours vert (parcourt `Tool.values()`).

Nettoyage : résidu de test laissé dans le projet Test — `/Test/bidon.txt` (contenu `42`)
et les dossiers vides `/Test/src/foo/bar/`. À supprimer quand voulu.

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
