# Plan : `RefreshProject` en mode Conductor

TL;DR — Le LLM écrit le code lui-même, l'IA guide étape par étape. Analyse descendante :
on part du contrat (`ITool` / enum `Tool`), on descend vers l'intégration (enum), puis
vers l'implémentation (`doTooling`), et enfin les cas d'erreur. But du tool : invalider le
cache du workspace Eclipse quand des fichiers changent hors d'Eclipse (git pull, éditeur
externe, CLI) — sinon `GrepFiles` / `SearchFiles` / markers lisent une vue périmée.

## Niveau 0 — Le contrat à remplir (`src/main/agentium/core/tool/ITool.java`)

Avant de coder, relire le contrat : `getName()` est dérivé automatiquement du nom de
classe (`getSimpleName().replace("Tool", "")`) → la classe doit s'appeler
`RefreshProjectTool` pour que le nom du tool soit `RefreshProject`. À fournir :
`getDescription()`, `getParameters()`, `getRequiredParameters()`, `doTooling(...)`.
Décision à prendre : `getModes()` — par défaut tous les modes (refresh est inoffensif et
utile en Ask pour resynchroniser la vue), ou Agent-only comme `BuildProject`.
Recommandation : laisser le défaut (tous modes).

## Niveau 1 — L'intégration (`src/main/agentium/core/tool/Tool.java`)

Remplacer le commentaire `// RefreshProject` par
`RefreshProject(new RefreshProjectTool()),` (position alphabétique déjà réservée).
C'est tout le câblage : `ChatView`, `Settings` et `RequestBuilder#buildTools()` se
pilotent déjà depuis l'enum.

## Niveau 2 — L'implémentation (`src/main/agentium/core/tool/RefreshProjectTool.java`)

Squelette calqué sur `DeleteFileTool` (le plus proche) :
- Paramètre : `project` (required) — réutiliser `ParameterReader#retrieveProject()`
  qui lit le paramètre `project` et résout via `JdtFinder#findProject` (déjà testé,
  erreur propre si projet inconnu), puis `.getProject()` pour récupérer l'`IProject`.
  Alternative : `ResourcesPlugin.getWorkspace().getRoot().getProject(name)` + garde
  `!project.exists()` — plus direct, moins de dépendance JDT. Au choix, la 2ᵉ version
  est recommandée (refresh n'a rien à voir avec le modèle Java).
- Action : `project.refresh(true, IResource.FORCE, new NullProgressMonitor())` —
  `true` = rafraîchissement local d'abord, `FORCE` = forcer la resynchronisation même
  si le timestamp semble cohérent. Le monitor : `NullProgressMonitor`, cohérent avec
  `DeleteFileTool` / `MoveFileTool` (appel déjà hors thread UI).
- Réponse : verdict compact conforme aux conventions (« Project X refreshed. »).

## Niveau 3 — Les cas d'erreur (à traiter dans `doTooling`)

- Projet inexistant → `ToolExecutionException("Project [...] does not exist.")`
  (format aligné sur `MoveFileTool`).
- Projet fermé (`!project.isOpen()`) → trancher : refuser (« Project X is closed »)
  ou rouvrir (`project.open(...)`) ? Recommandation : refuser — rouvrir un projet est
  un effet de bord trop surprenant pour un tool de refresh.

## Étapes ordonnées

1. Relire `ITool.java`, `DeleteFileTool.java` et `MoveFileTool.java` (contrat + gabarit).
2. Créer `RefreshProjectTool.java` : squelette vide, getDescription, paramètres
   (`project` required), `getModes` (défaut). Compiler — le build PDE valide le contrat.
3. Implémenter `doTooling` : résolution du projet, garde `exists()`, garde `isOpen()`,
   `refresh(true, FORCE, NullProgressMonitor)`, verdict.
4. Enregistrer dans l'enum `Tool` (remplacer `// RefreshProject`).
5. Vérifier `ToolTest#testToolRequiredParameters` (parcours `Tool.values()` automatiquement).
6. Test en conditions réelles : créer un fichier via l'explorateur système hors Eclipse,
   vérifier que `GrepFiles` ne le voit pas, appeler `RefreshProject`, le voir apparaître.

## Risques & alternatives

1. `IResource.FORCE` peut être coûteux sur gros workspace — acceptable ici (un projet
   ciblé, pas le workspace entier).
2. Alternative écartée : refresh de tout le workspace (`getRoot().refresh(...)`) — plus
   générique mais plus lent et moins prévisible ; le ciblage projet est le bon grain.
3. Si un jour un besoin « refresh d'un sous-dossier » se manifeste : ajouter un paramètre
   optionnel `path` (via `ParameterReader#readRessourcePath`) — extensible sans casser.

## Vérification

- Build `BuildProject` vert (0 erreur) après chaque palier.
- `ToolTest` toujours vert (nouveau paramètre `project` required respecté).
- Test réel T1 : fichier créé hors Eclipse → invisible → `RefreshProject` → visible.
- Test réel T2 : projet fermé → message d'erreur clair, pas d'exception brute.