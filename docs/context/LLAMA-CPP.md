# Context — llama.cpp & schéma des tools

> Document de référence sur le comportement de llama.cpp face aux appels de tools
> mal formés. Né après le chantier « messages d'erreur auto-porteurs » et le fix
> du builder `Parameter` (`this.parameter.properties`).

## 📦 Background

Agentium envoie à llama.cpp un schéma JSON OpenAI des tools (`RequestBuilder#buildTools()`
→ `Tool#getParameters()`). Ce schéma déclare les noms de paramètres, leurs types et
leurs `properties` (pour les objets imbriqués, ex. les items de `edits` dans `EditFile`).

**Constat clé** : llama.cpp **valide les appels de tool contre le schéma** et refuse
les appels dont les paramètres ne correspondent pas au schéma déclaré. C'est un
comportement de garde en amont — le LLM ne peut pas émettre de noms de paramètres
inconnus sans que l'appel soit bloqué.

## ✅ Ce qui a été découvert

### Le bug du builder (fixé)

Dans `agentium.core.model.request.Tool.Function.Parameters.Parameter.Builder#properties(...)`,
les assigns se faisaient **sans `this.`** :

```java
// AVANT (bug)
public Builder properties(String name, Parameter parameter) {
    if (parameter.properties == null) {        // ← variable locale du builder, pas le champ
        parameter.properties = new HashMap<>();
    }
    parameter.properties.put(name, parameter);
    return this;
}

// APRÈS (fix)
public Builder properties(String name, Parameter parameter) {
    if (this.parameter.properties == null) {
        this.parameter.properties = new HashMap<>();
    }
    this.parameter.properties.put(name, parameter);
    return this;
}
```

**Conséquence du bug** : les `properties` n'étaient jamais attachées au `Parameter`
→ `getProperties()` retournait `null` → le schéma JSON envoyé au LLM était **incomplet**
(pas de `properties` pour les items d'objet, ex. `edits`) → le LLM ne connaissait pas
les noms `oldText`/`newText` et émettait `searchText`/`replaceText` par habitude.

**Conséquence du fix** : le schéma est complet → llama.cpp connaît les noms exacts →
il bloque les appels avec des paramètres erronés **en amont**.

### Le comportement de llama.cpp

- **Schéma complet** → llama.cpp refuse les appels dont les paramètres ne matchent pas
  le schéma (noms inconnus, types invalides, propriétés manquantes). Le LLM reçoit
  une erreur et doit réémettre.
- **Schéma incomplet** (le bug) → llama.cpp ne peut pas valider ce qu'il ne connaît pas →
  les appels erronés passent → c'est au tool de les rejeter (d'où les messages d'erreur
  auto-porteurs).

## 🛡️ Les messages d'erreur auto-porteurs (filet de sécurité)

Même avec le schéma complet, les exceptions `MissingArgumentToolExecutionException`
et `MissingValueArgumentToolExecutionException` restent utiles pour les modèles qui
ignorent le schéma ou hallucinent. Format (validé par `EditFileParameterTest`) :

```
Tool 'EditFile' call rejected: missing required parameter `oldText`.
Expected parameters: {filePath, edits[{oldText, newText}]}.
Received keys: {filePath, edits[{searchText, replaceText}]}.
Re-issue the tool call with the exact expected parameter names.
```

- `{...}` pour les objets/maps, `[...]` pour les listes (formatage récursif).
- Le message nomme le paramètre fautif, liste les clés attendues **et** reçues.
- Implémenté dans `ToolExecutionException#requireds(...)` / `#received(...)`,
  utilisées par les deux exceptions dans `agentium.core.tool.parameter`.

## 📋 Leçons

- **Toujours vérifier que le schéma JSON envoyé au LLM est complet** — un `properties`
  manquant rend le schéma muet sur les objets imbriqués, et le LLM invente les noms.
- **llama.cpp valide contre le schéma** — c'est une protection, pas un obstacle : elle
  empêche les appels mal formés d'atteindre le tool.
- **Les messages d'erreur ne remplacent pas le schéma** — ils sont un filet, pas le
  mécanisme principal. Le schéma complet est la première ligne de défense.
- **Le bug du `this.` manquant** est classique en Java (shadowing de variable) — il
  compilait sans erreur car la variable locale masquait le champ.

## 📋 Follow-ups

- [ ] Vérifier que **tous** les tools ont un schéma complet (pas de `properties` manquant
  sur les objets imbriqués) — `EditFileTool` est le seul avec des objets imbriqués
  (`edits`), mais à vérifier si d'autres tools en ajoutent.
- [ ] Documenter le comportement llama.cpp dans `docs/context/Prompt.md` (section HTTP)
  ou le laisser dans ce fichier — à trancher.
- [ ] Si un jour le schéma change (nouveaux tools avec objets imbriqués), relancer
  `EditFileParameterTest` pour valider le formatage des messages.