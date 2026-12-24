# EditFileTool — Contexte de conception

> Grossave du contexte de discussion pour reprise future (agent Agentium, mode Eclipse).
> Outil d'édition SEARCH/REPLACE inspiré de `insert_edit_into_file` (Copilot) mais simplifié pour modèles locaux.

## Objectif & choix d'architecture

- **Pourquoi un outil d'édition** : `WriteFile` seul coûte cher en tokens de sortie (réécriture complète) et risque d'altérer du contenu non recopié. L'édition ciblée réduit coût et risque.
- **Pourquoi PAS un fuzzy-matcher type Copilot** : `insert_edit_into_file` repose sur un modèle très capable + logique floue côté serveur. Avec un modèle local, hallucination de contexte = edit appliqué au mauvais endroit, échec silencieux.
- **Approche retenue** : format structuré SEARCH/REPLACE en JSON (validé par le schema), matching tolérant, échec propre et détectable. Proche du format SEARCH/REPLACE d'Aider.
- **Sub-agents écartés pour l'instant** : contexte 256K configuré côté serveur. À reconsidérer plus tard (sous-agent unique "recherche/lecture seule", itérations bornées).

## Contrat de l'outil

### Paramètres
- `filePath` : chemin **workspace-relative** (ex: `/Project/subfolder/filename.ext`). Confinement à l'IDE : jamais de chemin absolu, jamais hors workspace. Les system prompts (`META-INF/ask.system.prompt.md`, `agent.system.prompt.md`) sont à jour en ce sens. Le vrai verrou est côté Java : `normalize()` + `startsWith(workspaceRoot)`.
- `edits` : array de `{search, replace}`, tous sur le même fichier, sans chevauchement.

### Algorithme de `doTooling`
1. Lire le fichier, `split("\n", -1)` (le `-1` est crucial : sinon lignes vides finales perdues et delete qui insère une ligne vide).
2. `findUniqueMatch` pour chaque edit — sur le fichier **original**, avant toute modification :
   - sliding window ligne à ligne, comparaison `strip()` (ignore tabs vs espaces) ;
   - 0 occurrence → « not found, re-read and retry » ;
   - ≥2 occurrences → « ambiguous, add more context » ;
   - search vide → rejeté (via `ParameterReader.readEdits`).
3. `sortMatch` : tri par position croissante.
4. `checkOverlaps` : après tri, chevauchement ssi `current.start < previous.end` (adjacents `[10,20)`/`[20,25)` autorisés). Message avec ligne 1-based + première ligne du search (tronquée ~60 car.).
5. Application **en ordre décroissant de position** (`.reversed()`) : le splice ne décale que le contenu après la position modifiée. L'ordre d'envoi du modèle n'importe jamais.
6. `applyOne` : recollage avant / REPLACE brut / après. **Aucune ré-indentation** : le REPLACE du modèle copie verbatim du fichier, indentation correcte par construction. Risque accepté : indentation cassée visible via diagnostics, réparable en un edit.
7. Réponse : mini-diff par edit (`-`/`+`), numéros de ligne **1-based, "avant édition"** (position dans le fichier d'origine — seule que le modèle peut recouper).

### Bugs rencontrés et corrigés (leçons)
1. `matchesAt` indexait `searchlines` des deux côtés au lieu de `filelines[start+line]` vs `searchlines[line]`.
2. `applyOne` ré-insérait `getSearchLines()` au lieu de `getReplaceLines()`.
3. `subList` = vues : modification pendant itération → `ConcurrentModificationException`. Copier avec `new ArrayList<>(view)`.
4. `split("\n")` sans `-1` : lignes vides finales tronquées + delete cassé.
5. `+ 1` hors des parenthèses de `formatted()` → concaténé au message au lieu d'incrémenter l'argument.
6. « Edit #%d » recevait des numéros de ligne → incohérence sémantique.

### Principes de conception
- **Matching tolérant** (strip, CRLF) mais **sortie brute** (REPLACE inséré tel quel).
- **Validate all → apply all** : en cas d'erreur, aucun edit appliqué (jamais d'état mixte).
- **Messages d'erreur actionnables** : chaque erreur dit au modèle quoi faire — c'est la boucle de feedback qui rend l'outil fiable avec un modèle local.
- **Pas de regex** : contenu LLM = risque de motif invalide ; le string-compare ne peut pas échouer de parsing.
- **Zéro sur-ingénierie** : pas de ré-indentation, pas de vrai diff (position connue), pas d'optimisation premature.

## Tests à écrire (règles AGENTS.md : un test par méthode critique, branch coverage)
1. `testMatchFound` — bloc unique trouvé à la bonne position ;
2. `testReplaceApplied` — le REPLACE remplace bien le SEARCH ;
3. `testMultipleEditsOrderedCorrectly` — edits désordonnés, tous appliqués ;
4. `testDeleteEmptyReplace` — replace vide supprime les lignes ;
5. `testOverlapsThrow` — `[10,20)` + `[15,18)` → exception ;
6. `testSearchEndsWithEmptyLine` — couvre le `split("\n", -1)` ;
7. (bonus) `testAdjacentSpansOk` — `[10,20)` + `[20,25)` ne lève pas ;
8. (bonus) `testSearchAmbiguous` — 2 occurrences → erreur.

## Fichiers impliqués
- `src/main/agentium/core/tool/EditFileTool.java` — l'outil ;
- `src/main/agentium/core/tool/parameter/SearchReplace.java` — DTO `{search, replace, startSearchMatch}` ;
- `src/main/agentium/core/tool/parameter/ParameterReader.java` — lecture `filePath`/`edits` ;
- `META-INF/agent.system.prompt.md` / `ask.system.prompt.md` — prompts (chemins workspace-relative) ;
- `docs/TOOLS-PRIORITY.md` — `EditFile` = itération 3 (Implémentation).

## Exemple d'appel JSON

```json
{
	"name": "editFile",
	"arguments": {
		"filePath": "/Project/src/Foo.java",
		"edits": [
			{
				"search": "public String getName() {\n\treturn name;\n}",
				"replace": "public String getName() {\n\treturn this.name;\n}"
			}
		]
	}
}
```


