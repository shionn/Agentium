---
title: "AGENTS.md"
type: conventions
status: done
---

# AGENTS.md

Conventions du projet — stockées dans le dépôt (versionnées), à respecter dans tous les projets.

## Règle d'or

Si une tâche se révèle impossible sans enfreindre une autre règle, arrêtez votre traitement et exposez le problème à l'utilisateur.  
L'utilisateur a toujours raison sur les décisions de test, de code et d'exécution — sauf si cela contredit cette règle d'or (ex: demande impossible).

## Outils d'édition (à respecter absolument)

Lire, écrire et modifier les fichiers du projet avec UNIQUEMENT les outils Eclipse (`eclipseReadFile`, `eclipseWriteFile`, `eclipseEditFile`, etc.). Ne PAS utiliser les outils disque ou le shell pour l'I/O de fichiers dans ce dépôt : cela désynchronise le cache d'Eclipse.

**IMPORTANT :** Les chemins fournis aux outils Eclipse doivent être relatifs au workspace (ex: `/Agentium/path`) et non absolus sur le disque (ne JAMAIS commencer par `/home/`). Un chemin commençant par `/home/` sera interprété comme un sous-dossier du projet actif, créant une structure imbriquée incorrecte.

## Structure du projet

- Ce n'est PAS un projet Maven (Tycho/Eclipse), c'est un plugin Eclipse utilisant les outils de build d'Eclipse.
- **Layout** — sources dans `src/main`, tests dans `src/test` (dossier à compiler aussi).
- **Compilation** — UNIQUEMENT via Eclipse (`eclipseBuildProject`) : il n'y a pas de build Maven en console. Ne jamais compiler avec `mvn`/`javac`.

## Normes de code

- **SRP** — chaque classe a une seule responsabilité.
- **Pas de `static` non justifié** — c'est un comportement de classe (création d'instance, singleton) ; plus dur à mocker ou à injecter ; limite l'évolutivité.
- **Indentation** — utiliser uniquement des tabulations (tabs), pas d'espaces.
- **KISS** — Keep It Simple, Stupid.
- **Pas de commentaires évidents** — ne pas commenter ce que le code fait déjà explicitement (ex: `// retourne toto` sur un getter). Un commentaire doit porter une intention métier ou expliquer une décision non triviale.

## Tests unitaires

- **Nommage** — méthodes de test commencent par `test`, en CamelCase, jamais en `snake_case`.
- **Stack technique** — JUnit6 uniquement. Pas d'AssertJ ni Mockito disponibles. Assertions via les méthodes natives de JUnit (`org.junit.jupiter.api.Assertions`). Mockage « à l'ancienne » : créer une classe `Fake` qui hérite de la classe ciblée et surcharge le comportement ; jamais de reflection ni d'injection par réflexion.
- **Visibilité** — classe de test et ses méthodes sont `public`.
- **Injection en test** — ne pas utiliser la réflexion pour définir des champs `private` (désuet, fragile). Privilégier les Fake.
- **Couverture des branches** — chaque branche de code doit être testée ET assertée. Un `if`/`else`, un `switch`, un `catch` : au moins une méthode de test par chemin, avec une assertion qui vérifie le résultat attendu sur ce chemin (pas seulement l'exécution).

## Build & compilation

- **Compilation** — UNIQUEMENT via Eclipse (`eclipseBuildProject`). Les erreurs incrémentales peuvent être périmées après delete+rewrite.
- **Validation** — autorité = `eclipseReadProjectProblems` ("No problems") + validation javac directe si nécessaire.

## Exécution des tests

- Pour un projet Eclipse RCP/OSGi : `eclipseRunJavaTests projectName=<nom> usePluginTest=false errorCount=20`.
- Ne PAS utiliser de commande shell pour exécuter les tests — le classpath OSGi n'est pas disponible hors Eclipse.

## Leçons & conventions opérationnelles (Agentium)

### Timeout intermittent `connect timed out` (racine + fix)
ChatView est pré-insérée (`inject="true"` dans plugin.xml) → chargée au démarrage IDE → le `HttpClient` était instancié IMMÉDIATEMENT en constructeur de LlmClient, capturant un connectTimeout figé/stale (souvent 0).  
**Fix** : l'instanciation du HttpClient a été décalée à la requête. Dans `/Agentium/src/main/agentium/core/client/LlmClient.java`, `httpClient` est volatile + cache mutable reconstruit par `httpClient()` qui lit les getters CURRENTS des settings (`getConnectTimeoutMs()`) au moment de chaque appel (listModels/chat/stream). Garde-fou `Math.max(1, …)` requis car HttpClient rejette une durée ≤ 0 (`PT0S`).

### `Bundle.getBundleId()` retourne un `long`, pas `String`
Wrapper OBLIGATOIRE en `String.valueOf(...)` (sinon "incompatible types: long cannot be converted to String"). Utilisé dans ChatService pour qualifier le ScopedPreferenceStore par l'ID du bundle.

### Désynchronisation Eclipse↔disque
`eclipseWriteFile`/`eclipseEditFile` mettent à jour le cache Eclipse ; appeler `eclipseRefreshProject` pour flusher sur disque avant toute vérification shell, puis confirmer l'état réel via `shell cat`.

### ChatView
Interface réécrite et validée par shionn : ne PAS la modifier sauf demande explicite.
