---
title: "Contexte — Fix streaming affichage token par token"
date: 2026-11-30
tags: [context]
status: done
---

## Mise à jour — 2026-11-30

### Progression
- shionn signalait que le texte IA s'affichait d'un coup à la fin : plus de rendu think + réponse token par token.
- Analyse racine identifiée (voir Décisions). Correction appliquée sur `LlmClient.stream()` et `ChatService.chat()`. Build Eclipse propre, aucune erreur.

### Progression
- shionn signalait que le texte IA s'affichait d'un coup à la fin : plus de rendu think + réponse token par token.
- Analyse racine identifiée (voir Décisions). Correction appliquée sur `LlmClient.stream()` et `ChatService.chat()`. Build Eclipse propre, aucune erreur.

### Nouveau sujet — règles de test dans AGENTS.md (2026-11-30)
- shionn veut modifier les règles de test : **JUnit6 uniquement** (build Eclipse simpliste, pas d'AssertJ ni Mockito). Mockage via classes `Fake` (héritage + surcharge), assertions natives JUnit. Pas de reflection/injection par réflexion.
- Nouvelle règle ajoutée : chaque branche (`if`/`else`, `switch`, `catch`) testée ET assertée par chemin.

### Nouveau sujet — layout du projet, ce n'est PAS Maven (2026-11-30)
- shionn a créé le dossier `src/test`. Build révélait l'erreur « src/test/ is missing from source.. » → **ajout de `src/test/` dans `source..` de `/Agentium/build.properties`** pour que les tests soient compilés. Compilation UNIQUEMENT via Eclipse (`eclipseBuildProject`) : jamais `mvn`/`javac`.

- shionn veut modifier les règles de test dans AGENTS.md : build Eclipse simpliste, **JUnit6 uniquement** (pas d'AssertJ ni Mockito).
- Mockage « à l'ancienne » via classes `Fake` qui héritent et surchargent le comportement ; assertions natives JUnit. Pas de reflection/injection par réflexion.
- Nouvelle règle ajoutée : chaque branche de code (`if`/`else`, `switch`, `catch`) doit être testée ET assertée — validation de la logique, pas seulement son exécution.

- shionn signalait que le texte IA s'affichait d'un coup à la fin : plus de rendu think + réponse token par token.
- Analyse racine identifiée (voir Décisions). Correction appliquée sur `LlmClient.stream()` et `ChatService.chat()`. Build Eclipse propre, aucune erreur.

### TODOs
- [ ] shionn teste en live que le think puis la réponse apparaissent bien incrémentalement dans l'UI.

### Décisions
- **Racine du bug** : `LlmClient.stream()` accumulait tout le flux SSE dans une `List<StreamingEvent>` avant de retourner `events.stream()`. Le `.forEach(onDelta)` ne démarrait donc qu'après réception totale → affichage d'un coup à la fin.
- **Fix** : `stream()` émet DIRECTEMENT chaque chunk via un callback (`Consumer<StreamingEvent> onEvent.accept(...)`), plus aucun tampon liste. Signature passée de `Stream<StreamingEvent>` à `void`.
- **ChatService** : appel changé en `client.stream(request, onDelta)`. Parsing reasoning_content + content conservé → think et réponse arrivent incrémentalement. Stop reste opérationnel au milieu de la génération.
