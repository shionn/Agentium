# Outils Agent — Priorité & Séquençage

**Objectif:** Aide à la conception d'architecture  
**Principe:** Analyse FIRST, écriture LAST (SRP + itérations verticales)

---

## 🗂️ Structure: 3 Itérations

| Itération | Thème                | Outils                        | Use-Case Principal                    |
|-----------|----------------------|-------------------------------|---------------------------------------|
| **1**     | Analyse & Exploration| `SearchFiles`, `GrepFiles`<br>`ListProject`, `FindJavaType`<br>`FindReferences` | Explorer le projet, comprendre la structure & dépendances |
| **2**     | Proposition          | `AskUser`, `ReadProjectProblems` | Proposer des solutions, bloquer si critique |
| **3**     | Implémentation       | `WriteFile`, `EditFile`<br>`RefreshProject`, `RunTests`<br>`BuildProject` | Créer/modifier du code, valider compilation/tests |

---

## 📋 Démonstration d'usage (Conception)

```
Étape 1: Recherche par pattern
  → SearchFiles("*.Test.java")    // Trouver tous les tests
  → GrepFiles(query="TODO")       // Explorer les TODOs existants

Étape 2: Exploration du package
  → ListProject(path="/Agentium/src/main/agentium/core/config")
     // Structure visuelle d'un sous-module

Étape 3: Analyse des dépendances
  → FindJavaType("agentium.core.tool.Tool")
  → FindReferences("/Agentium/src/main/agentium/core/tool/Tool.java")
     // Qui utilise Tool ? (impact analysis)

Étape 4: Validation qualité
  → ReadProjectProblems()         // Lister les warnings/errors
  → AskUser("OK pour cette architecture?")
```

---

## ✅ Status des outils Actuels

| Outil | Itération | Statut | Notes                     |
|-------|-----------|--------|---------------------------|
| ReadFile | 1      | ✅ Fait   | Déjà implémenté           |
| SearchFiles | 1    | ✅ Fait   | Wildcard, `limit` clampé 1..500 |
| GrepFiles | 1     | ✅ Fait   | Sous-dossiers via `ParameterReader#readRessourcePath` |
| ListProject | 1    | ✅ Fait   | Lister les projets (aucun paramètre) |
| FindJavaType | 1   | ❌ Missing | Trouver type Java         |
| FindReferences | 1  | ✅ Fait   | Analyse dépendances       |
| AskUser | 2      | ✅ Fait   | `InputDialog` modal via `syncExec` |
| ReadProjectProblems | 2 | ✅ Fait | Markers triés par sévérité, `limit` 1..500 |
| WriteFile | 3     | ✅ Fait   | Écrire fichiers sources   |
| EditFile | 3      | ✅ Fait   | Modifier fichiers         |
| DeleteFile / MoveFile | 3 | ✅ Fait | Absents du tableau d'origine |
| RefreshProject | 3 | ❌ Missing | Sync Eclipse←Disque       |
| RunTests | 3      | ❌ Missing | eclipseRunJavaTests       |
| BuildProject | 3   | ✅ Fait   | Build incrémental + markers via `MarkerFormatter` |

---

## 🚫 Règles à respecter (conforme AGENTS.md)

1. **SRP:** Chaque outil = une classe unique, responsabilité claire
2. **Test par chemin:** `test*` en CamelCase, un test public par méthode critique
3. **Branch coverage:** Chaque branche (if/else) testée ET assertée
4. **No static non-justifié:** Comportement de classe (singleton OK si justifié)
5. **Tabulations uniquement:** Jamais d'espaces pour l'indentation

---

## ⏭️ Prochaine étape

Définir l'**ordre exact** dans Itération 1 avec un use-case concret → planifier via `planWithPlanAgent` → implémenter via `buildWithDev`.

## Autre idée 
- Analyse de Dépendances : Un outil capable de générer ou d'analyser un graphe de dépendances entre les classes ou les modules. Cela permet à l'agent de comprendre l'architecture globale et l'impact des changements (au-delà des références simples). (peut etre avec JDepend)
- Analyse de Métriques de Code : Calculer des métriques (complexité cyclomatique, nombre de lignes de code, etc.). Ceci aide l'agent à prioriser les zones critiques ou les points chauds (hotspots) du code.
- Analyse des Fichiers de Configuration : Un outil spécifique pour parser les fichiers de build (pom.xml, build.gradle). Cela permet de connaître les dépendances externes et l'environnement de compilation sans avoir à utiliser un GrepFile sur un format complexe.
- Rapport de Couverture de Tests : Un outil pour lire et interpréter les rapports de couverture de tests. Cela permet à l'agent d'analyser non seulement ce qui est codé, mais ce qui est testé.
