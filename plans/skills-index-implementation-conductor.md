# Plan: Implémenter l'index des skills (Conductor, analyse descendante)

> Plan Conductor : l'utilisateur implémente chaque étape, l'IA guide et relit entre
> les étapes. Contrat à respecter : `docs/context/Skill.md` (section « Contract the
> implementation must respect »).
>
> **Principe : analyse descendante** — on part du comportement observable (le prompt
> contient la section `<skills>` avec l'entrée `context`), on descend jusqu'aux
> primitives (lister un dossier, parser une ligne). Chaque étape livre un maillon
> vérifiable de la chaîne, du haut vers le bas ; les maillons bas sont implémentés
> en dernier, une fois que le haut a une forme stable.

## Chaîne descendante

```
[1] Prompt contient <skills> avec l'entrée context     ← comportement observable
        └─ [2] PromptReader substitue {SKILLS_INDEX}
                └─ [3] Index = texte "nom + chemin + description" par skill
                        └─ [4] Front-matter parsé (name, description)
                                └─ [5] Liste des *.md de /{PROJECT}/.agentium/skills/
```

## Étape 1 — Cible observable : voir l'index dans le prompt (test de référence)

Définir d'abord le résultat final sous forme vérifiable, sans écrire de code :

- Critère d'acceptation : après redémarrage d'Eclipse, le prompt construit en
  session contient une section `<skills>` listant le skill `context` (nom +
  description + chemin), et **plus le placeholder littéral** `{SKILLS_INDEX}`.
- Ce critère sert de test de référence pour toutes les étapes suivantes : chaque
  maillon intermédiaire doit, une fois en place, rapprocher le prompt de ce critère.

Vérification : c'est le critère des étapes 5 et 6 — rien à coder ici.

## Étape 2 — Substituer `{SKILLS_INDEX}` dans `PromptReader#readRaw`

Maillon haut : brancher la substitution dans
`src/main/agentium/core/prompt/PromptReader.java`, à côté du cas `{AGENT_MD_CONTENT}`.

- Même forme que le cas existant : `else if ("{SKILLS_INDEX}".equals(line.trim()))`
  → ajouter le texte d'index au builder.
- Pour l'instant, appeler une méthode de la classe de l'étape 3 **avec un stub**
  (retourne une chaîne fixe, ex. le contenu attendu de l'index pour le skill
  `context`) — le but est de valider le câblage en prompt **avant** d'écrire la
  logique. Pas d'injection DI, un `new` suffit (comme `new FileReader()`).
- Aucun changement dans les 4 prompts : les placeholders sont déjà en place.

Vérification : `BuildProject` vert ; session → le prompt contient la section
`<skills>` avec la chaîne du stub (le placeholder a disparu).

## Étape 3 — Produire le texte d'index : une ligne par skill

Maillon intermédiaire : dans la nouvelle classe (ex. `SkillIndexReader`), la
méthode qui fabrique le texte d'index, branchée sur des données **en dur**
d'abord (liste de skills codée en dur imitant le scan), pour isoler le formatage.

- Format : en-tête annonçant que les skills se chargent avec `ReadFile` + une
  entrée par skill : nom, chemin workspace-relatif, description.
- Liste vide → en-tête seul ou chaîne vide (le prompt ne casse jamais).
- Texte court : index permanent, injecté à chaque tour.

Vérification : affichage console/breakpoint du texte produit depuis le stub ;
le prompt de l'étape 2 contient maintenant ce texte formaté (données en dur).

## Étape 4 — Parse du front-matter : `name` + `description`

Maillon bas-niveau : remplacer les données en dur par le parse réel.

- Lire le contenu via `FileReader` (même mécanique que `PromptReader#readFile`
  pour l'`AGENTS.md`), repérer le bloc `---` en tête, extraire `key: value`
  jusqu'au `---` fermant, retourner `name` + `description`.
- Cas « pas de front-matter » / `description` absente : log + lister avec
  « (no description) » — décision actée, le prompt ne casse jamais.
- Ignorer les autres clés sans erreur (`when` réservé au futur).

Vérification : sur `.agentium/skills/context.md`, le parse retourne
`name=context` + la description ; sur un `.md` sans front-matter, pas d'exception.

## Étape 5 — Lister les fichiers skills : la primitive de base

Maillon le plus bas : remplacer la liste codée en dur par le scan réel du dossier.

- `ResourcesPlugin.getWorkspace().getRoot()` + `getFolder(new Path(...))`, comme
  `FileReader` pour les fichiers ; filtre `IResource.FILE` + extension `md`
  (insensible à la casse), **pas de récursion** (décision « flat only »).
- **Gardes obligatoires** : `Context.getInstance().getProjectName() == null` →
  liste vide (piège `/null/...` documenté dans le TODO) ; dossier inexistant →
  liste vide (le build du prompt ne doit jamais échouer).
- Erreurs : `Platform.getLog(...)` inline au point d'usage (pas de champ
  `ILog static final` — décision actée, cf. leçons `PromptReader` / Tycho).

Vérification : breakpoint sur un projet sans dossier `skills/` → liste vide sans
exception ; sur Agentium → `context.md` trouvé.

## Étape 6 — Valider le comportement observable (étape 1)

Retour en haut de la chaîne : le critère de l'étape 1 doit être satisfait de bout
en bout, sans stub ni donnée en dur.

1. Session ouverte → demander « charge ce context » en pointant
   `docs/context/Skill.md` → le LLM trouve le skill `context` dans l'index, le
   charge avec `ReadFile`, suit ses instructions (flow Jira).
2. Une demande sans rapport ne déclenche aucun chargement.
3. Cas limite : projet sans dossier `skills/` → prompt construit, section vide.

## Étape 7 (optionnelle) — Test de convention

Décision encore ouverte dans `Skill.md` : test style `ModeTest` parcourant
`skills/*.md` et vérifiant `name` == nom de base du fichier. Fait seulement si le
contrat de nommage doit être protégé.

## Risques & points de vigilance

- **`Context#getProjectName() == null`** : le garde de l'étape 5 est la seule
  protection (le chat exige un projet en l'état, mais le garde coûte rien).
- **Placeholder non substitué** : d'abord visible en prompt verbatim jusqu'à
  l'étape 2 — benign mais à ne pas confondre avec un bug.
- **Performance** : l'index relit tous les skills à chaque build du prompt ;
  acceptable (quelques fichiers), cache à ne envisager que si ça devient lent.
- **Ordre inverse de l'habitude** : en analyse descendante, on valide le haut
  avec des stubs — résister à la tentation de « finir le bas avant de câbler le
  haut », sinon on câble dans le vide.
- **Style** : l'utilisateur code — l'IA guide et relit, ne réécrit pas.

## Vérification globale

- `BuildProject` : 0 erreur, pas de nouveau warning.
- `RunTests` : 42 tests existants toujours verts.
- Critère de l'étape 1 satisfait à l'étape 6 (validation réelle).