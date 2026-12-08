# Plan : Résolution robuste du « projet en cours » dans Agentium

## 1. Contexte
- **Objectif** : récupérer le *projet source ouvert* de façon fiable pour y insérer un contexte `[PROJECT:<nom>]` avant chaque message utilisateur (actuellement `RequestBuilder.buildUserMessage()`).
- **Problème actuel** (`/Agentium/src/main/agentium/core/model/request/builder/RequestBuilder.java:61-74`) : la chaîne de navigation
  `activeWorkbenchWindow → activePage → activeEditor → editorInput.getAdapter(IFile.class) → getProject()` échoue *silencieusement* (project = null, donc ligne contexte omise) quand l'éditeur actif n'est pas backed par un IFile : ChatView pré-insérée (`inject="true"`), terminal, console texte, aide, ou aucun fichier open. C'est pourquoi « ce que j'ai fait ne fonctionne pas ».
- **Choix validé avec l'utilisateur** (option 1) : conserver la sémantique *projet du fichier source ouvert*, mais rendre la résolution robuste sans changer le comportement visible quand un fichier Java est bien en premier plan.

## 2. Décisions de conception
- **Découplage / SRP** : extraire la logique pure « quel projet vient de l'éditeur actif ? » dans une classe dédiée `CurrentProjectResolver`, indépendante du builder et testable sans UI live. `RequestBuilder` ne fait plus que *demander* le projet → améliore l'encapsulation (le builder reste ignorant des détails Eclipse UI).
- **Idiome Eclipse robuste** : utiliser `IWorkbenchPart.getAdapter(IFile.class)` sur la part active plutôt que de percer manuellement `editorInput`. Cela traverse les inputs encapsulés et évite le null silencieux. Fallbacks conservatifs (voir architecture) pour rester dans la sémantique « fichier source ouvert ».
- **UI-agnostic vs UI** : la résolution reste un accès à l'état de session Eclipse (thread UI toléré ici, comme le reste du builder). Pas de persistance, pas d'état stocké.

## 3. Architecture / flux
### Classe `CurrentProjectResolver` (nouveauté) — package `agentium.core.context`
```java
public class CurrentProjectResolver {
    public IProject resolveFromActiveEditor() { ... } // null si aucun fichier source ouvert
}
```
Logique d'ordre strict :
1. `IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();` — null → pas de projet.
2. `IWorkbenchPage page = window.getActivePage();` — null/fermée (démarrage IDE) → pas de projet.
3. **Nouveau** : récupérer la *part* active via le provider locatif : `page.getActivePart(false)` ou adapter de la page ; puis `part.getAdapter(IFile.class)`. Cela remplace l'escalade manuelle éditeur/input et traverse les wrappers d'input.
4. Si part n'expose pas directement IFile, essayer `editorInput` de l'éditeur actif comme fallback (comportement actuel).
5. `IProject project = file.getProject();` — null si le fichier est hors workspace → pas de projet.

### Flux dans `RequestBuilder.buildUserMessage()`
- Remplacer le bloc 63-71 par : `IProject project = new CurrentProjectResolver().resolveFromActiveEditor();` puis garder l'ajout du `TextContent("context:[PROJECT:" + ... + "]")`.

## 4. Fichiers affectés (chemins workspace-relatifs)
**Nouveau :**
- `/Agentium/src/main/agentium/core/context/CurrentProjectResolver.java`
- `/Agentium/src/test/agentium/core/context/CurrentProjectResolverTest.java`

**Modifié :**
- `/Agentium/src/main/agentium/core/model/request/builder/RequestBuilder.java` — supprimer la navigation inline, déléguer au resolver (lines 62-74). Imports Eclipse UI (`IWorkbenchWindow`, `PlatformUI`) devenus inutiles dans ce fichier → les retirer.
**Non modifié :** `/Agentium/docs/TOOLS.md`, `ListProjectTool.java`, tests existants.

## 5. Règles & contraintes
- **Tabulations uniquement**, code indenté avant `eclipseWriteFile` (l'outil ne reformate pas). Chemins workspace-relatifs `/Agentium/...`.
- **SRP** : `CurrentProjectResolver` a une seule responsabilité ; le builder reste un assembleur de message.
- **Pas de reflection / Fake par sous-classe** (convention Agentium) — pour les tests UI, ne pas mock PlatformUI via reflection mais tester la logique pure du resolver avec des entrées contrôlées (voir test strategy).
- **Null-safe partout** : chaque niveau renvoie « absent » sans exception ; jamais de NPE.
- Le `context:[PROJECT:...]` reste conditionnel — omis quand aucun fichier source n'est ouvert (comportement visible préservé).

## 6. BDD / acceptance (chaque scénario → test nommé)
1. **Fichier Java open en premier plan** (happy path)
   - GIVEN un projet « Agentium » avec `src/main/.../Foo.java` et cet fichier comme `IFile` adapté par la part active
   - WHEN on appelle `resolveFromActiveEditor()` / `build(buildUserMessage)`
   - THEN retourne/projette le nom « Agentium », message contient `context:[PROJECT:Agentium]`. → `testResolvesProjectFromOpenJavaFile` (unit) + `testBuildUserMessageIncludesCurrentProject` (unit).
2. **Aucun fichier source open** (ChatView pré-insérée / terminal / console texte) — l'état du bug
   - GIVEN part active dont l'adapter IFile est null et aucun editorInput IFile
   - THEN `resolveFromActiveEditor()` retourne null ET le message n'a pas de ligne PROJECT. → `testResolvesNullWhenNoSourceFileOpen` (unit).
3. **Fichier open mais hors workspace** (`getProject() == null`)
   - GIVEN un IFile dont `getProject()` est null
   - THEN resolver retourne null, pas d'exception NPE. → `testIgnoresFilesOutsideWorkspace`.
4. **Aucune fenêtre active** (démarrage IDE) — branche window==null
   - THEN resolver retourne null sans NPE. → `testHandlesNoActiveWindow` (unit).
5. **Part/page absente** (page fermée au démarrage) — branches page/part null
   - THEN resolver retourne null sans NPE, chaque branche testée ET assertée. → `testHandlesNullPageAndPart` (unit).

Chaque branche if/else/catch du resolver est couverte par un des scénarios ci-dessus avec assertion du résultat attendu.

## 7. Test strategy
- Tests unitaires JUnit5 dans `/Agentium/src/test/agentium/core/context/CurrentProjectResolverTest.java`, style existant (`test*` CamelCase, assertions explicites).
- **Testabilité** : `resolveFromActiveEditor()` doit être testable sans lancer PlatformUI/Eclipse UI. Le resolver encapsule l'accès à `PlatformUI.getWorkbench().getActiveWorkbenchWindow()`. Pour couvrir les branches de navigation (part/éditeur/input null, fichier hors workspace), il faut soit (a) injecter un *proxy* d'état de session au lieu de hardcoder PlatformUI, soit (b) utiliser des Fakes par sous-classe sur les types UI où c'est possible. Le plan recommande **(a)** : introduire une petite injection d'un `EclipseSessionView`/état testable si cela reste cohérent avec le style Agentium ; sinon documenter que ces branches sont couvertes en revue manuelle + build, et ne pas forcer de reflection (interdit par convention).
- **Build/vérif** : après implémentation, `eclipseReadProjectProblems projectName=Agentium` puis `eclipseRunJavaTests projectName=Agentium usePluginTest=false errorCount=20`.

## 8. Questions ouvertes
- **Aucune bloquante identifiée**. Point de vigilance seulement : si l'injection d'état de session (7) heurte le style Agentium, on se contente des branches couvrables par sous-Fake et revue manuelle.
