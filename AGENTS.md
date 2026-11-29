---
title: "AGENTS.md — ShionnAgents"
type: conventions
status: done
---

# AGENTS.md — ShionnAgents

Conventions du projet — stockées dans le dépôt (versionnées), à respecter dans tous les projets.

## Outils d'édition (à respecter absolument)
Lire, écrire et modifier les fichiers du projet avec UNIQUEMENT les outils Eclipse (`eclipseReadFile`, `eclipseWriteFile`, `eclipseEditFile`, etc.). Ne PAS utiliser les outils disque ou le shell pour l'I/O de fichiers dans ce dépôt : cela désynchronise le cache d'Eclipse. IMPORTANT: Les chemins fournis aux outils Eclipse doivent être relatifs au workspace (ex: /LlamaProxy/path) et non absolus sur le disque (ne JAMAIS commencer par /home/). Un chemin commençant par /home/ sera interprété comme un sous-dossier du projet actif, créant une structure imbriquée incorrecte.


## Applicable à TOUS les langages

- **SRP** — chaque classe a une seule responsabilité.
- **Pas de `static` non justifié** — c'est un comportement de classe (création d'instance, singleton) ; plus dur à mocker ou à injecter ; limite l'évolutivité.
- **Indentation** — utiliser uniquement des tabulations (tabs) pour l'indentation, pas d'espaces.
- **KISS** 
- **Pas de commentaires évidents** — ne pas commenter ce que le code fait déjà explicitement (ex: `// retourne toto` sur un getter, ou `<!-- test -->`). Un commentaire doit porter une intention métier ou expliquer une décision non triviale.


## Langage du projet

- **Pas de Python** — inmaintenable.

## Java (ignorer si ce n'est pas du Java)

- **Lombok `@Data`** — génère des GETTERS et SETTERS (retournant `void`) pour tous les champs ; ne jamais chaîner des setters (`a.b().c()`) car ils retournent `void`.
- **Nommage des tests** — les méthodes de test commencent par `test`, en CamelCase, jamais en `snake_case`.
- **Assertions AssertJ** — ajouter un `.as("message explicatif")` à chaque assertion, pour qu'un échec affiche la raison.
- **Visibilité des tests** — la classe de test et ses méthodes sont `public` (pas la visibilité par défaut de JUnit 5, peu intuitive).
- **Injection des valeurs de test** — ne pas utiliser la réflexion pour définir des champs `private` (désuet, fragile). On peu utiliser Mockito et `@InjectMock` pour inejecté des champs privé.
- **Réflexion** — ne pas utiliser la réflexion pour accéder à des membres `private` (ni champs, ni méthodes) : on ne casse pas la blackbox d'une classe.
