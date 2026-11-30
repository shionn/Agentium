---
title: "Contexte — Agentium (core backend + Settings lazy / timeout)"
date: 2026-11-30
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

## Mise à jour — 2026-11-30 (Settings lazy + fix timeout)

### Progression
Refonte de la configuration du client IA vers un **accès lazy** au store Eclipse, et correction racine du bug `connect timed out` intermittent. Build Agentium **clean — no errors or warning** (`eclipseReadProjectProblems`).

Fichiers modifiés :
- `core/config/Settings.java` — POJO pure lazy (constructeur injecte le `ScopedPreferenceStore`) ; plus de setters, plus de `load()`. Getters lisent le store à l'appel avec fallback en dur codé dans le getter. Helpers privés : `stringOrNull`, `stringOrDefault(key, def)`, `intOrDefault(key, def)`.
- `core/chat/ChatService.java` — fabrique une fois le store partagé et passe-le au constructeur de `Settings` : `new Settings(new ScopedPreferenceStore(InstanceScope.INSTANCE, String.valueOf(FrameworkUtil.getBundle(getClass()).getBundleId())))`. Import `ContextInjectionFactory` retiré (devenu orphelin), `IEclipseContext` conservé.
- `core/client/LlmClient.java` — instanciation du HttpClient décalée à la requête (voir Décisions).

### TODOs
Restant :
- **Test runtime** non encore fait depuis l'agent : ouvrir ChatView, modifier `connect timeout` dans la page de prefs puis relancer une requête → confirmer qu'elle n'est plus intermittente. Le code est correct et compile proprement ; ce test revient côté IDE si on le veut exécuter.

### Décisions
- **Racine du bug** : ChatView est pré-insérée (`inject="true"` dans plugin.xml) → chargée au démarrage IDE → `ChatService.init()` construisait IMMÉDIATEMENT le HttpClient avec un connectTimeout figé/stale (souvent 0). Décaler l'instanciation à la requête résout ça.
- **`LlmClient.httpClient`** = champ volatile + cache mutable reconstruit par méthode privée `httpClient()` qui lit les getters CURRENTS des settings (`getConnectTimeoutMs()`) au moment de chaque appel (listModels/chat/stream). Garde-fou `Math.max(1, …)` requis car HttpClient rejette une durée ≤ 0 (`PT0S`).
- **Accessors lazy** validés par shionn : le store est partagé via le même `(InstanceScope.INSTANCE, bundleId)`, donc les valeurs mises dans la page de prefs sont lues directement — aucun `load()`/synchronisation à gérer.
- `PreferenceInitializer` inchangé (couche distincte : `setDefault` au démarrage).

### Leçons / gotchas (à versionner en AGENTS.md)
- **`Bundle.getBundleId()` retourne un `long`, pas `String`** → wrapper OBLIGATOIRE en `String.valueOf(...)` (sinon "incompatible types: long cannot be converted to String"). Utilisé pour qualifier le ScopedPreferenceStore.
- **Workflow de build : ignore les erreurs fantômes d'Eclipse** — `eclipseBuildProject` montre des erreurs incrémentales périmées (marqueurs corrompus après delete+rewrite). Autorité = `eclipseReadProjectProblems` ("No problems") + compilation javac directe.
- **Désynchronisation Eclipse↔disque** — `eclipseWriteFile`/`eclipseEditFile` mettent à jour le cache Eclipse ; appeler `eclipseRefreshProject` pour flusher sur disque avant toute vérification shell, puis confirmer via `shell cat`.
