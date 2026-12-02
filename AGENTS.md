---
title: "AGENTS.md"
type: conventions
status: done
---

# AGENTS.md

Conventions du projet — stockées dans le dépôt (versionnées), à respecter dans tous les projets.

## Regle d'or

Si une tĉhe se revele impossible sans efreindre une autre regle, arrete ton traitement et expose le propbleme à l'utilisateur.  

## Outils d'édition (à respecter absolument)

Lire, écrire et modifier les fichiers du projet avec UNIQUEMENT les outils Eclipse (`eclipseReadFile`, `eclipseWriteFile`, `eclipseEditFile`, etc.). Ne PAS utiliser les outils disque ou le shell pour l'I/O de fichiers dans ce dépôt : cela désynchronise le cache d'Eclipse. IMPORTANT: Les chemins fournis aux outils Eclipse doivent être relatifs au workspace (ex: /Agentium/path) et non absolus sur le disque (ne JAMAIS commencer par /home/). Un chemin commençant par /home/ sera interprété comme un sous-dossier du projet actif, créant une structure imbriquée incorrecte.

## Structure du projet

Il ne s'agit pas d'un projet Maven, c'est un projet de plugin Eclipse utilisant les outil de build d'eclipse. 
- Ne pas ajouter de pom.xml. Ne pas le convertir en projet Maven. 
- **Layout du projet — particulier, ce n'est PAS un projet Maven (Tycho/Eclipse).** Sources dans `src/main`, tests dans `src/test` (dossier à compiler aussi). La compilation se fait UNIQUEMENT via Eclipse (`eclipseBuildProject`) : il n'y a pas de build Maven en console. Ne jamais compiler avec `mvn`/`javac`.


## Norme de code à appliquer

- **SRP** — chaque classe a une seule responsabilité.
- **Pas de `static` non justifié** — c'est un comportement de classe (création d'instance, singleton) ; plus dur à mocker ou à injecter ; limite l'évolutivité.
- **Indentation** — utiliser uniquement des tabulations (tabs) pour l'indentation, pas d'espaces.
- **KISS** 
- **Pas de commentaires évidents** — ne pas commenter ce que le code fait déjà explicitement (ex: `// retourne toto` sur un getter, ou `<!-- test -->`). Un commentaire doit porter une intention métier ou expliquer une décision non triviale.


## test unitaire

- **Nommage des tests** — les méthodes de test commencent par `test`, en CamelCase, jamais en `snake_case`.
- **Stack technique des tests — build Eclipse simpliste : JUnit6 uniquement.** Pas d'AssertJ ni de Mockito disponibles. Assertions via les méthodes natives de JUnit (`org.junit.jupiter.api.Assertions` : `assertEquals`, `assertTrue`, `assertFalse`, etc.). Mockage « à l'ancienne » : créer une classe `Fake` qui hérite de la classe ciblée et surcharge le comportement ; jamais de reflection ni d'injection par réflexion.
- **Visibilité des tests** — la classe de test et ses méthodes sont `public` (pas la visibilité par défaut de JUnit 5, peu intuitive).
- lors de l'ecriture d'un test unitaire il ne faut pas modifier le code `main` par facilité. On 
- **Injection des dépendances en test** — ne pas utiliser la réflexion pour définir des champs `private` (désuet, fragile). Privilégier les Fake : une classe qui hérite de l'original et surcharge le comportement.
- **Couverture des branches — chaque branche de code doit être testée ET assertée.** Un `if`/`else`, un `switch`, un `catch` : au moins une méthode de test par chemin, avec une assertion qui vérifie le résultat attendu sur ce chemin (pas seulement l'exécution). Le but est que toute la logique soit validée.

## Leçons & conventions opérationnelles Agentium

- **Timeout intermittent `connect timed out` (racine + fix)** — ChatView est pré-insérée (`inject="true"` dans plugin.xml) → chargée au démarrage IDE → le `HttpClient` était instancié IMMÉDIATEMENT en constructeur de LlmClient, capturant un connectTimeout figé/stale (souvent 0). Fix : l'instanciation du HttpClient a été décalée à la requête. Dans `/Agentium/src/main/agentium/core/client/LlmClient.java`, `httpClient` est volatile + cache mutable reconstruit par `httpClient()` qui lit les getters CURRENTS des settings (`getConnectTimeoutMs()`) au moment de chaque appel (listModels/chat/stream). Garde-fou `Math.max(1, …)` requis car HttpClient rejette une durée ≤ 0 (`PT0S`).
- **`Bundle.getBundleId()` retourne un `long`, pas `String`** — wrapper OBLIGATOIRE en `String.valueOf(...)` (sinon "incompatible types: long cannot be converted to String"). Utilisé dans ChatService pour qualifier le ScopedPreferenceStore par l'ID du bundle.
- **Compilation : UNIQUEMENT via Eclipse** — ne JAMAIS compiler en console (`javac`/shell) pour valider du code Java dans ce dépôt. `eclipseBuildProject` régénère le bytecode avec la JDK/config projet (ici JDK21) ET à l'emplacement que Eclipse exécute réellement (`bin/`) ; compiler manuellement en shell compile avec une JDK différente (ex: JDK25), écrit ailleurs, et ne met PAS à jour ce qu'Eclipse charge → on teste du code qui n'existe pas. Autorité de validation = `eclipseReadProjectProblems` ("No problems") + éventuellement un build Eclipse complet via l'outil, jamais javac direct.
- **Workflow de build : ignore les erreurs fantômes d'Eclipse** — `eclipseBuildProject` montre des erreurs incrémentales périmées (marqueurs corrompus après delete+rewrite). Autorité = `eclipseReadProjectProblems` ("No problems") + compilation javac directe.
- **Désynchronisation Eclipse↔disque** — `eclipseWriteFile`/`eclipseEditFile` mettent à jour le cache Eclipse ; appeler `eclipseRefreshProject` pour flusher sur disque avant toute vérification shell, puis confirmer l'état réel via `shell cat`.
- **ChatView** — interface réécrite et validée par shionn : ne PAS la modifier sauf demande explicite.
- **Exécution des tests — OSGi/Tycho** — pour un projet Eclipse RCP/OSGi, `eclipseRunJavaTests` avec `usePluginTest=false` lance les tests JUnit6 sans démarrage OSGi complet. Commande : `eclipseRunJavaTests projectName=<nom> usePluginTest=false errorCount=20`. Ne PAS utiliser de commande shell pour exécuter les tests — le classpath OSGi n'est pas disponible hors Eclipse.
- **Obedience inconditionnelle** — obéir **toujours et sans réserve** aux ordres explicites de l'utilisateur. Si une instruction est donnée, l'exécuter immédiatement sans tergiverser, sans demander confirmation, sans contredire. L'utilisateur a toujours raison sur les décisions de test, de code et d'exécution. Si une demande semble impossible, essayer quand même avec les moyens disponibles.

