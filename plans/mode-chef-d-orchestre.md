# Plan : Mode « Conductor » (guide itératif sans écriture)

Ajouter un 4ᵉ mode `Conductor` où l'IA guide l'utilisateur qui code lui-même : outils strictement en lecture seule, prompt dédié décrivant la boucle de suivi (l'IA indique quoi faire et où → l'utilisateur implémente → « c'est fait » → l'IA relit les fichiers modifiés, signale les problèmes → étape suivante). Réponses techniques ciblées, jamais de solution complète par défaut ; snippets autorisés sur demande explicite uniquement. Granularité des consignes : des « cailloux » — étapes de taille moyenne, ni atomisées (grain de sable) ni gros blocs flous (rocher). `WritePlan` reste fermé à ce mode. L'architecture actuelle (`ITool#getModes`, prompt par mode, Combo alimenté par `Mode.values()`) rend le changement minimal.

## Steps

1. Ajouter la constante `Conductor` dans `agentium/core/mode/Mode.java` (entre `Plan` et `Agent`) : label `Conductor`, description française du type « Guide pas à pas — l'utilisateur implémente, l'IA relit et oriente ».
2. Créer `META-INF/conductor.user.prompt.md` (nom imposé par `PromptReader#readUserPrompt` = `mode.name().toLowerCase()`) avec le bloc `<modeInstructions>` décrivant :
   - Rôle : chef d'orchestre — indique quoi faire et dans quel fichier/classe ; l'utilisateur écrit le code à sa façon.
   - Boucle de suivi : consigne → attente du « c'est fait » → relecture des fichiers concernés (`ReadFile`/`GrepFiles`) → retour ciblé (ce qui va, ce qui ne va pas) → consigne suivante. Ne pas supposer quels fichiers ont changé : relire ceux de la consigne ou demander.
   - Granularité « cailloux » : une étape = une unité de sens cohérente (une méthode, une classe, une petite fonctionnalité) ; ni micro-étapes atomisées, ni gros lots vagues ; ajustable sur demande de l'utilisateur.
   - Réponses techniques ciblées, pas d'algorithme complet ; snippet de code uniquement sur demande explicite.
   - Respecter les conventions du projet (`AGENTS.md` déjà injecté) quand l'IA guide : noms, structure, style existants.
   - Ne jamais affirmer « j'ai modifié le fichier » ; aucun outil d'écriture disponible.
3. Laisser `WritePlanTool#getModes` inchangé (`Mode.Plan` seul) — aucun changement nécessaire.
4. Mettre à jour la javadoc de classe de `Mode` (mention du nouveau mode) et `docs/context/TODO.md` : reformuler le chantier « Maître d'œuvre » en décisions actées (nom `Conductor`, `WritePlan` exclu, snippets souples, granularité cailloux, boucle de suivi, rappel `AGENTS.md`).

## Dépendances

- L'étape 2 dépend de l'étape 1 : le fichier `META-INF/conductor.user.prompt.md` doit correspondre au nom d'enum en minuscules, sinon NPE dans `PromptReader#readRaw` (garde `is == null` du backlog non résolue).
- Aucun prérequis de configuration ni migration ; aucun autre fichier à câbler (`ChatView`, `RequestBuilder`, `Settings` se pilotent déjà depuis l'enum).

## Risques et cas limites

- **Dérive vers le code complet** : le modèle peut proposer de longs blocs malgré le prompt — atténuation par des règles explicites et validation en conditions réelles ; affiner le prompt si nécessaire.
- **Granularité mal calibrée** : selon les tâches, le « caillou » nature change — le prompt doit laisser l'IA juger et l'utilisateur recadrer (« plus petit » / « plus gros ») sans que ce soit un cas d'erreur.
- **Relecture après « c'est fait »** : l'IA ne sait pas seule quels fichiers ont bougé — le prompt doit l'inciter à relire les fichiers de la consigne ou à demander, plutôt que de supposer.
- **Confusion de mode** : l'historique n'est pas vidé au changement de mode (décision actée) — bonne pratique : nouvelle conversation après changement de mode.

## Vérification

- Lancer `ToolTest#testToolRequiredParameters` (parcourt `Tool.values()` et `Mode.values()`).
- Manuel : sélectionner `Conductor` dans le Combo de `ChatView`, simuler la boucle (consigne caillou → « c'est fait » → relecture → étape suivante), confirmer qu'aucun tool d'écriture n'est injecté (`RequestBuilder#buildTools` via `Mode#getTools`).