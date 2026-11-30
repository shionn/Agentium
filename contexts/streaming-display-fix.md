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

### TODOs
- [ ] shionn teste en live que le think puis la réponse apparaissent bien incrémentalement dans l'UI.

### Décisions
- **Racine du bug** : `LlmClient.stream()` accumulait tout le flux SSE dans une `List<StreamingEvent>` avant de retourner `events.stream()`. Le `.forEach(onDelta)` ne démarrait donc qu'après réception totale → affichage d'un coup à la fin.
- **Fix** : `stream()` émet DIRECTEMENT chaque chunk via un callback (`Consumer<StreamingEvent> onEvent.accept(...)`), plus aucun tampon liste. Signature passée de `Stream<StreamingEvent>` à `void`.
- **ChatService** : appel changé en `client.stream(request, onDelta)`. Parsing reasoning_content + content conservé → think et réponse arrivent incrémentalement. Stop reste opérationnel au milieu de la génération.
