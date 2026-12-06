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
| SearchFiles | 1    | ❌ Missing | Recherche par wildcard    |
| GrepFiles | 1     | ❌ Missing | Regex/text search         |
| ListProject | 1    | ❌ Missing | Lister fichiers/package   |
| FindJavaType | 1   | ❌ Missing | Trouver type Java         |
| FindReferences | 1  | ❌ Missing | Analyse dépendances       |
| AskUser | 2      | ❌ Missing | Question l'utilisateur    |
| ReadProjectProblems | 2 | ❌ Missing | Validation qualité        |
| WriteFile | 3     | ❌ Missing | Écrire fichiers sources   |
| EditFile | 3      | ❌ Missing | Modifier fichiers         |
| RefreshProject | 3 | ❌ Missing | Sync Eclipse←Disque       |
| RunTests | 3      | ❌ Missing | eclipseRunJavaTests       |
| BuildProject | 3   | ❌ Missing | eclipseBuildProject       |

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
