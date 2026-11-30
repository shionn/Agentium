# Agentium — implémentation périmètre Backend/Logique (option 2)

## Contexte / Décision
- Changement `agentium-core` = 22 tâches vertesfield Eclipse RCP/Tycho.
- shionn a réécrit l'interface `ChatView` à la main et veut la garder intacte → **scope limité aux tâches backend/logique : Setup (1.x), Core LLMClient (2.x), buffer/modes (3–5.x), skills/conventions (6.x)**. Interface 6b/7 exclue.
- Pas de tests unitaires écrits par moi (instruction shionn) ; je vérifie uniquement la compilation (`mvn compile`).

## Contraintes d'environnement découvertes
- Projet Tycho pur : `.project`/`.classpath`/MANIFEST, JavaSE-21, **pas de `pom.xml`**.
- `.m2` contient SWT + core Equinox mais **PAS org.eclipse.ui** → impossible de compiler toute classe important UI en offline.
- Réseau disponible (Maven Central reachable) ; `jakarta.inject-api 2.0.1` présent dans `.m2`.

## Architecture choisie — Core UI-agnostic
- Ajouter un `pom.xml` Tycho pour satisfaire la tâche 1.2, mais **toutes les classes de logique backend ne doivent importer QUE JDK + jakarta.inject** (jamais org.eclipse.ui). Elles compilent donc offline et s'intègrent dans l'OSGi à l'exécution.
- Package : `com.agentium.core` (backend) — séparé du package UI existant `agentium.views`.

## Classes à créer (core backend, JDK-only)
1. **config/Settings.java** — singleton léger (pas de static injustifié → holder class simple), charge endpoint + clé depuis préférences Agentium (`PreferenceConstants`). Getters/setters Lombok-free simples.
2. **model/ChatMessage.java** — `@Data` : role, content, timestamp, type (USER/ASSISTANT/REASONING). Pas de setter chaîné.
3. **core/LlmClient.java** — POST `/v1/chat/completions` Bearer auth, forme OpenAI (`messages`, `model`, `stream:true`), runtime model list via GET `/v1/models`. Méthodes : `chat(String systemPrompt, List<ChatMessage> history)`, `listModels()`. Timeout/retry/rate-limiting configurables. Streaming optionnel (SSE).
4. **core/Mode.java** — enum Ask / Plan / Agent avec per-mode system prompt + tool whitelist : NONE pour Ask/Plan ; `{create_file, insert_edit_into_file}` pour Agent.
5. **core/RequestAssembler.java** — assemble `messages = [systemPrompt(mode), ...historyBuffer]` selon le mode ; gère injection AGENTS.md (conventions) si présent.
6. **context/HistoryBuffer.java** — `List<ChatMessage>` partagé par tous les modes, prependu à chaque requête ; survit aux switches Ask→Plan→Agent et changement de modèle. Méthode `add(ChatMessage)` + `messages()`.
7. **compression/** (tâche 2.3) — mode manuel (verbatim jusqu'au clic) + auto ~200k tokens : extraction déterministe pattern-based des décisions/étapes en fenêtre compactée ; work-tracker interne de sous-étapes pour reprise après résumé (D9).
8. **skills/** (tâches 6.x) — découverte `*.agents/skills/<name>/SKILL.md` sur projets Eclipse ouverts + ShionnAgent partagé ; injection AGENTS.md des deux sources dans chaque requête.

## Conventions respectées (AGENTS.md)
- SRP, pas de static injustifié, indentations TABS SEULEMENT, KISS, pas de Python.
- Lombok `@Data` sans chaînage de setters ; tests CamelCase public + AssertJ `.as(...)` (mais PAS d'écriture de test ici).
- Mockito/@InjectMock au lieu de la réflexion pour l'injection de champs privés — mais comme je ne veux PAS écrire de test, cette règle n'applique pas à du code de test.

## Fix streaming token-par-token (correction shionn : affichage d'un coup à la fin)

**Racine du bug** — `LlmClient.stream()` accumulait TOUT le flux SSE dans une `List` avant de retourner `events.stream()`. Le `.forEach(onDelta)` ne démarrait donc qu'après réception totale → tout s'affichait d'un coup.
- Correction : `stream()` émet DIRECTEMENT chaque chunk via un callback (pas de List tampon). Suppression du `java.util.ArrayList` / `List<StreamingEvent>` import inutilisé à venir.

## Vérification
- `mvn compile` doit réussir (core JDK-only ; UI reste dans le plugin Tycho existant).
- Tâche 1.1 : endpoint reachable confirmé (401 attendu avec clé placeholder) — round-trip réel nécessite une clé valide fournie par shionn à l'exécution.
