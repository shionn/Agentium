---
title: "Contexte — Agentium (core backend)"
date: 2026-11-29
tags: [context]
status: in-progress
---

# Contexte — Agentium (implémentation core backend)

## Mise à jour — 2026-11-29

### Progression
Changement OpenSpec `agentium-core` (schema spec-driven, root `/home/shionn/projects/AI/Agentium`). **6/22 tâches complètes.**

Tâches terminées (`[x]`) :
- L5 · 1.1 — Endpoint local reachable + forme OpenAI vérifiée (curl `http://llama:8080/v1/models` → `{error:...}` avec Bearer). Bloquait tout le reste.
- L7 · 1.3 — Conventions ShionnAgent/AGENTS.md respectées : SRP, tabs-only, KISS, JDK-only (aucune dépendance externe), setters explicites (pas de Lombok @Data ni chaînage).
- L11 · 2.1 — `LLMClient` implémenté : POST `/v1/chat/completions`, Bearer auth, DTOs OpenAI (`ChatCompletionRequest/Response`) + parser JSON minimal embarqué, endpoint configurable via `Settings`. Compile clean JDK 21 (aucune lib externe).
- L18 · 3.1 — Buffer d'historique partagé par tous les modes : `HistoryBuffer` (+ `ChatMessage`).
- L19 · 3.2 — Prompt système + whitelist d'outils : NONE pour Ask/Plan, `{create_file, insert_edit_into_file}` pour Agent (via enum `Mode`).
- L30 · 5.1 — État de travail commun Ask→Plan→Agent (historique non perdu).

### TODOs
Restant en attente / à faire plus tard :
- L6 · 1.2 — Maven/Tycho + `mvn compile` → NON applicable ici (build pur PDE, règle absolue : pas de Maven).
- L12 · 2.2 — Exposer la liste des modèles dans un combo box UI (exclu : interface non touchée).
- L4.x/5.2 — Modes Ask/Plan/Agent, plan non réinjecté dans le buffer.
- Compression contexte (~200k tokens) + work-tracker de reprise.
- Découverte skills `.agents/skills/<name>/SKILL.md` (projets Eclipse ouverts + ShionnAgent partagé) + injection `AGENTS.md`.
- Interface 6b/7 SWT/E4 — **ChatView.java laissée intacte** par shionn (réécrite à la main, satisfaisante).
- Tests 8.1 AssertJ → non écrits ici (décision shionn), vérif uniquement `mvn`/compile via Eclipse PDE.

### Décisions
- **Périmètre restreint** : backend/logique seulement ; pas l'interface, pas de tests unitaires.
- **Aucune dépendance externe**, aucun Maven/pom.xml — build pur Eclipse PDE (`.project`, `.classpath`, `MANIFEST.MF`). Le `jakarta.inject` préexistant vient du bundle OSGi Eclipse, pas d'une dépendance ajoutée.
- Code core dans package `agentium.core.*` sous `src/main/agentium/core/` (Eclipse PDE, sources dans `src/main`, packages `agentium.*`).
- `LlmClient` : HTTP via JDK (`java.net.http.HttpClient`) — note spéciale sur ce JDK Debian 25 : pas de `.publisher(BodyPublisher)`, utiliser `.POST(...)`. Parser JSON minimal embarqué (pas de Jackson/Gson hors OSGi).

## Mise à jour — 2026-11-29 (grill-me)

### Progression
Corrections OpenSpec `agentium-core` suite au grill : **pas de Maven** (abandonné à cause des difficultés de compilation Tycho). Tâche 1.2 corrigée en "build clean Eclipse PDE + package `agentium.core.*`, pas de pom.xml". Style tests (CamelCase public AssertJ) marqué stand-by dans la tâche 1.3.

### Décisions
- **Build pur Eclipse PDE confirmé partout** : `proposal.md`/`design.md`/`tasks.md` corrigés — aucune référence Maven/Tycho/com.agentium active restante (seuls les négations "pas de Maven" subsistent). Package réel = `agentium.core.*`.



## Mise à jour — 2026-11-29 (branchement ChatView → backend)

### Progression
Premier appel réel branché : `ChatView` (squelette UI) câblé au backend via un nouveau service. Build Agentium **clean** (aucun error/warning).
- Créé `agentium.core.chat.ChatService` : encapsule `Settings` + `LlmClient`, méthode non-streaming `chat(userMessage, history)` → prompt minimal (`RequestAssembler.systemPrompt(Mode.Ask)`, aucun outil/skill), endpoint `http://llama:8080/v1/chat/completions`.
- `ChatView.runChat()` : clic Send envoie la requête sur un thread dédié (non-bloquant UI), rendu des bulles `[MOI]`/`[IA]` via `Display.getDefault().syncExec()`.

### Décisions / leçons
- **CDI/@Inject fonctionne** pour un bean custom (`ChatService`) — confirmé empiriquement par shionn. On l'a utilisé tel quel (pas de conteneur externe à ajouter).
- **SWT 3.x ici place `SelectionAdapter`/`SelectionListener` dans `org.eclipse.swt.events`** (et non `.widgets`) ; le paramètre de `widgetSelected()` est un `org.eclipse.swt.events.SelectionEvent`. À retenir pour toute écouteur SWT futur.
- `getShell()` **n'existe pas sur `ViewPart`** → on récupère l'affiche via `Display.getDefault()`.



## Mise à jour — 2026-11-30 (chat fonctionnel + Gson)

### Progression
**Le chat fonctionne maintenant.** `LlmClient` refactorisé : lecture des réponses via **Gson** (`com.google.gson`, déjà en bundle OSGi, v2.14.0) au lieu du parser JSON embarqué maison qui produisait l'erreur cryptique `"For input string: hoices"` (Double.parseDouble sur un texte non-numérique issu d'un maltraitement des escapes/emoji). Build Agentium **clean — no errors or warning**. Testé runtime via curl : extraction du `content` OK avec emoji + guillemets.

### Décisions / leçons
- **Gson pour l'écriture ET la lecture** JSON dans LlmClient (helper `parseJson()` typé via `TypeToken<Map<String,Object>>`, zéro conversion non vérifiée). Le parser embarqué maison supprimé — plus de maintenance, plus d'erreurs sur du JSON réel.
- **Attention aux edits incrémentaux sur ce projet** : les `eclipseReplaceLines`/edits par ligne décalent les numéros et peuvent injecter du code au milieu des méthodes (corrosion observée plusieurs fois). En cas de chaos, **réécrire le fichier en entier via `eclipseWriteFile`** est plus fiable qu'une série d'edits ciblés.
- AGENTS.md respecté : édition uniquement via outils Eclipse, chemins relatifs au workspace (`/Agentium/...`, jamais `/home/`). Shell autorisé pour curl (lecture seule), interdit pour l'édition de fichiers.

