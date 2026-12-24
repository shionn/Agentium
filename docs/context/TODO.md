# TODO — Points en suspens

> Complément de `Prompt.md` : liste des points restants, par priorité.
> Le système fonctionne en l'état — rien de bloquant.
> Dernière mise à jour : suppression des anciens system prompts confirmée.

## ✅ Nettoyage immédiat

- [x] **Supprimer les anciens `META-INF/{ask,agent,plan}.system.prompt.md`** — FAIT
  Obsolètes, non lus depuis l'adaptation de `PromptReader#readSystemPrompt()` (system unifié
  `META-INF/system.prompt.md`). Les fichiers ont bien été supprimés.

## 🟡 Backlog — robustesse `PromptReader` (se déclenche si un plantage survient)

- [ ] **Garde `is == null` dans `PromptReader#readRaw`** : NPE si un fichier de prompt manque
  dans `META-INF/` (le `BufferedReader` plante sur un `InputStream` null).
- [ ] **Garde `Context#getProjectName() == null`** : `line.replace("{PROJECT}", null)` lève une NPE
  et `readFile` construit le chemin `/null/.agentium/AGENTS.md`. Nécessaire si un jour
  `Context#isValued()` est relaxé pour permettre le chat sans projet sélectionné
  (en l'état, `ChatView#runChat` exige un projet → non bloquant).
- [ ] **`.trim()` sur la ligne `{AGENT_MD_CONTENT}`** : le test `"..."equals(line)` est strict ;
  une indentation dans un template casse la substitution silencieusement.
- [ ] **Le fallback "No AGENTS.md found" masque les vraies erreurs** : IOException/CoreException
  sont avalées dans `readFile` — logger l'erreur réelle.

## 🟡 Backlog — HTTP (`LlmClient` / `HttpUrlConnectionBuilder`)

- [ ] **Câbler ou supprimer `Settings#getMaxRetries()`** : existe (défaut 2) mais jamais utilisé
  par `LlmClient` — aucun retry n'est implémenté.
- [ ] **Remplacer le `System.out.println(reqStr)` de debug** dans `LlmClient#stream` par un logger
  avant stabilisation (utile temporairement pour les comparaisons de tokens vs logs llama.cpp).
- [ ] **Documenter ou corriger le `Math.max(1, timeout)`** de `HttpUrlConnectionBuilder#open` :
  une valeur 0/pas saisie devient 1 ms (et non "pas de timeout") — comportement surprenant.

## 🟢 Backlog — confusion de mode (seulement si le symptôme se reproduit)

- [ ] **Balise `[MODE: x]` en tête du system prompt** : divergence dès le token 0 + signal explicite.
- [ ] **Rappel du mode par tour** : réinjecter un `<reminderInstructions>` dans le dernier message
  user de `RequestBuilder#buildUserMessage`.
- [ ] **Log du mode à chaque build** dans `RequestBuilder#build()` (`[RequestBuilder] mode=...
  historySize=...`) pour diagnostic.
- Rappel : le vidage de l'historique au changement de mode reste **REJETÉ** (exigence de
  conservation du contexte). Bonne pratique : nouvelle conversation après changement de mode.

## ℹ️ Micro-détails (optionnel)

- [ ] **`WritePlanTool` : `content` vide accepté** (crée un `.md` vide) — passer par
  `readRequiredValuedStringParam("content")` si on veut être strict.
- [ ] **Boutons « Compresser » et « Historique » de `ChatView`** : créés mais non câblés
  (pas de `SelectionListener`) — à implémenter ou retirer.
