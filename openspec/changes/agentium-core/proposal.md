# Proposal

## Why

Nous construisons un assistant agentique Eclipse — une extension qui parle à des modèles d'IA **locaux** (via `llama.cpp`) directement dans l'IDE, sans dépendre du cloud. Pourquoi maintenant : les assistants IA existants pour développeurs sont soit cloud-only avec auth verrouillée sur GitHub Copilot/AI Peon (contexte partagé entre modes impossible), soit project-scoped et incapables de découvrir les skills `.md` à travers tout le dépôt. L'objectif est un "Copilot local" simple, sans profils/basculement contraignant, où l'IA lit, planifie et code avec accès aux conventions du projet (AGENTS.md) et aux skills multi-projets.

## What Changes

- **Chat agentique Eclipse** dans une sidebar dédiée, avec 3 modes basculeables reproduisant le comportement Copilot :
  - **Ask** — Q&A/conseil + recherche web uniquement, aucune modification de fichiers ; système prompt sans rôle d'édition, aucun outil d'écriture injecté.
  - **Plan** — génère un plan d'action et le sauvegarde en `.agents/plan/<nom>/PLAN.md` pour l'implémenter plus tard en Agent ; strictement interdit d'édition (seulement écrire le plan + répondre).
  - **Agent** — édition/codage complet : outils `create_file` / `insert_edit_into_file` injectés, rôle agent/developer.
- **Sélecteur de modèles indépendant du mode** — combo box dynamique multi-modèles ; changer de modèle ne reset PAS le contexte (buffer historique client).
- **Contexte partagé entre modes** via un buffer d'échanges maintenu par le client et renvoyé dans chaque requête (`messages`), donc conservé malgré switch de modèle ou de mode.
- **Découverte multi-projets des skills `.md`** — scan des projets Eclipse *ouverts* (structure fixe `.agents/skills/<nom>/SKILL.md`) ; découvrables depuis le projet courant ET un projet commun configurable (`ShionnAgent`).
- **Injection globale des conventions** — AGENTS.md du projet courant + de l'espace de travail commun injectés dans chaque requête, à côté du system prompt par mode.

## Capabilities

### New Capabilities

- `agentium-core`: Comportement central de l'assistant agentique Eclipse — client IA local OpenAI-compatible vers un endpoint `llama.cpp` (configurable), 3 modes (Ask/Plan/Agent) avec injection système + whitelist d'outils distinctes par mode, buffer historique client conservant le contexte malgré switch de modèle/mode, découverte multi-projets des skills `.md`, injection AGENTS.md multi-source.

### Modified Capabilities

_(Aucun — projet greenfield : pas de spec existante modifiée.)_

## Impact

- **Code** : nouveau plugin Eclipse PDE (sidebar SWT/E4), package `agentium.core.*`, Java 25, build pur PDE (`build.properties` → `bin/`) — pas de Maven/Tycho.
- **Dépendances** : runtime local `llama.cpp` (`llama-serve`) exposé sur un endpoint spec OpenAI configurable ; clé API fournie par l'utilisateur.
- **APIs** : point de terminaison `/v1/models` et `/v1/chat/completions` (Bearer auth) — l'agent assemble lui-même les messages système + historique.
- **Systèmes** : fichiers `.agents/plan/<nom>/PLAN.md` produits en mode Plan ; aucun changement d'Eclipse core, extension standalone.
