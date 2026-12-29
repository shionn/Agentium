# Plan: Implémenter le tool `RunTests`

Ajouter un tool `RunTests` qui exécute les tests JUnit d'un projet (ou d'une seule classe de test) via l'API de launch Eclipse, attend la fin sans timeout configurable (blocage de la conversation accepté), puis renvoie un verdict compact (succès/échecs + stack traces tronquées) dans le style `MarkerFormatter`. Validation finale : implémenter ce plan à la main via le mode `Conductor`.

## Étapes

1. Ajouter `org.eclipse.jdt.junit.core` et `org.eclipse.debug.core` au `Require-Bundle` de `/Agentium/META-INF/MANIFEST.MF`, puis recharger le bundle Eclipse.
2. Créer `/Agentium/src/main/agentium/core/tool/test/TestRunner.java` : encapsule `ILaunchManager#getLaunchMode` (`junit` si présent, sinon `run`), construit `ILaunchConfiguration` via `JavaRuntime#newTestLaunchConfigurationDelegate`, lance (`launch(mode, true)` pour buffer console) et attend avec `ILaunch#join()` (pas de timeout — décision : blocage accepté).
3. Extraire la sortie du launch dans `TestRunner` — approche exacte à décider à l'implémentation : `ITestListener` (`LaunchListenerManager`) en candidat prioritaire, repli `IStreamMonitor`/console ; formater le verdict dans un `TestResultFormatter` voisin de `MarkerFormatter`.
4. Créer `/Agentium/src/main/agentium/core/tool/RunTestsTool.java` en calquant `BuildProjectTool` : paramètres `project` (required, via `ParameterReader#retrieveProject`) et `testClass` (optionnel — pas de portée package, décision actée) ; `getModes()` → `Mode.Agent` + `Mode.Conductor` (validé par l'utilisateur) ; réponse = verdict + échecs formatés avec troncature « N more failures not shown ».
5. Déclarer `RunTests(new RunTestsTool())` dans l'enum `/Agentium/src/main/agentium/core/tool/Tool.java` (remplacer le commentaire `// RunTests()`).
6. Mettre à jour `/Agentium/docs/context/TODO.md` (ticket `RunTests`) et créer `docs/context/RunTests.md` : décisions, points ouverts, plan de test R1–R5 dont la validation en mode `Conductor`.

## Décisions actées

- **Modes** : `Agent` + `Conductor` validés — l'IA peut déclencher l'exécution en Conductor (non-éditoire, assumé).
- **Blocage accepté** : `join()` sans timeout — la conversation reste figée pendant l'exécution, assumption de l'utilisateur.
- **Portée** : projet entier ou une seule classe de test ; la portée package est rejetée (faible valeur, surface d'erreur LLM inutile). Évolution possible plus tard : `testClass#method`.
- **Extraction du résultat** : stratégie (listener vs stream monitor) à trancher à l'implémentation, l'API réelle de launch décidera.

## Risques et cas limites

- `org.eclipse.jdt.junit` peut ne pas être installé au runtime → repli `run` mode, ou message explicite « JUnit non disponible ».
- Projet sans test → launch vide : répondre « no test found » plutôt qu'un verdict positif trompeur.
- Échec de compilation : le launch échoue, la cause vit dans les markers → renvoyer `MarkerReader#findProblems` en complément.
- Sortie volumineuse (stack traces) → troncature par test et globale, cohérent avec `MarkerFormatter`.

## Vérification

- `ToolTest#testToolRequiredParameters` (parcourt `Tool.values()`) doit rester vert : `RunTestsTool#getParameters()` doit contenir `project`.
- Lancement réel dans une instance Eclipse tierce : suite verte, test volontairement rouge, classe inexistante, projet sans test.
- Validation en conditions réelles via le mode `Conductor` : l'IA guide l'implémentation puis déclenche l'exécution.