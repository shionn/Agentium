# Convention

## Règle d'or
Si une tâche se révèle impossible sans enfreindre une autre règle, arrêtez votre traitement et exposez le problème à l'utilisateur.  
L'utilisateur a toujours raison sur les décisions de test, de code et d'exécution — sauf si cela contredit cette règle d'or (ex: demande impossible).

## Outils et fichiers (à respecter absolument)
- Lire, écrire et modifier les fichiers du projet avec UNIQUEMENT les outils Eclipse (`eclipseReadFile`, `eclipseWriteFile`, `eclipseEditFile`, etc.). Ne PAS utiliser les outils disque ou le shell pour l'I/O de fichiers : cela désynchronise le cache d'Eclipse.
- Chemins workspace-relatifs (`/Agentium/path`) ; JAMAIS `/home/...` (interprété comme sous-dossier, structure incorrecte).
- Layout : sources dans `src/main`, tests ET dossier à compiler dans `src/test`.

## Normes de code
- **SRP** — chaque classe a une seule responsabilité.
- **Pas de `static` non justifié** — comportement de classe (instance, singleton) ; dur à mocker, limite l'évolutivité.
- **Indentation** — tabulations (`\t`) uniquement, jamais d'espaces. Écrire via `eclipseWriteFile`/`eclipseEditFile`, puis `Ctrl+Shift+F` : Eclipse reformate en tabs (config du dépôt l'impose).
- **Pas de commentaires évidents** — ne pas commenter ce que le code dit explicitement (`// retourne toto`). Un commentaire = intention métier ou décision non triviale.

## Tests unitaires — JUnit6 uniquement (pas AssertJ/Mockito)
- Méthodes `test*` en CamelCase, classe et méthodes publiques.
- Mockage via Fake : sous-classe qui surcharge le comportement ; jamais de reflection ni injection par réflexion.
- Couverture de branches : chaque branche (if/else, switch, catch) testée ET assertée — au moins une méthode de test par chemin avec assertion du résultat attendu.

## Build & exécution
- Compiler UNIQUEMENT via Eclipse (`eclipseBuildProject`) ; validation = `eclipseReadProjectProblems` ("No problems"). Jamais mvn/javac.
- Exécuter les tests : `eclipseRunJavaTests projectName=<nom> usePluginTest=false errorCount=20` (jamais de shell — classpath OSGi indisponible hors Eclipse).

## Leçons opérationnelles (Agentium) — appliquer sans re-décider
### Timeout intermittent `connect timed out`
ChatView pré-insérée (`inject="true"`) → chargée au démarrage IDE. HttpClient lit CURRENTS les getters des settings au moment de chaque appel ; `Math.max(1, …)` requis car HttpClient rejette ≤ 0 (PT0S).
### Bundle.getBundleId() retourne un long
Wrapper OBLIGATOIRE en String.valueOf(...) sinon "incompatible types: long cannot be converted to String".
### Désynchronisation Eclipse↔disque
`eclipseWriteFile`/`eclipseEditFile` mettent à jour le cache ; appeler `eclipseRefreshProject` avant toute vérification shell, puis confirmer via `shell cat`.
### ChatView
Interface réécrite et validée — ne PAS la modifier sauf demande explicite.
