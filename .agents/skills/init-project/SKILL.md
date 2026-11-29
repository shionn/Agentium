---
name: init_project
version: 1.0.0
status: done
---

# What
Cette skill automatise la création d'un nouveau projet Maven structuré pour l'écosystème ShionnAgent, avec une configuration standardisée des dépendances de test et de développement (Lombok).

# Why
Assurer l'homogénéité entre les projets en fixant les versions des bibliothèques critiques dès la création du squelette.

# How to use
Demander à l'agent de créer un projet avec les paramètres :
- `artifactId` / `name` (ex: "auth-service")
- `groupId` (défaut: "shionn")
- `javaVersion` (ex: 17, 21)
- `path` (chemin de création, défaut : "~/project/<NomDuProjet>")

# Logic for the agent
Lors de l'exécution, l'agent doit :
1. Créer le dossier racine à l'emplacement spécifié (par défaut : ~/project/<NomDuProjet>).
2. Générer le fichier `pom.xml` en utilisant une commande shell (`shellRunCommand`) pour garantir l'écriture sur disque (**Exclusion exceptionnelle à la règle de AGENTS.md**). Le fichier doit contenir :
   - `<groupId>`: Utilisateur ou "shionn"
   - `<artifactId>`: Nom du projet
   - `<version>`: 1.0.0-SNAPSHOT
   - `<properties>`: Définir le `maven.compiler.source` et `target` sur la version Java demandée.
3. Ajouter les dépendances suivantes :
   - `org.projectlombok:lombok` -> 1.18.38
   - `org.junit.jupiter:junit-jupiter` -> 6.1.3
   - `org.assertj:assertj-core` -> 3.27.7
   - `org.mockito:mockito-core` -> 5.25.0
4. Créer la structure de dossiers standard :
   - `src/main/java`
   - `src/test/java`
5. Ajouter un fichier `README.md` basique dans la racine.

# How to test
1. Exécuter avec les paramètres minimaux.
2. Vérifier que le dossier est créé avec un `pom.xml` valide (vérifié via shell).
3. Vérifier que toutes les dépendances ont les bonnes versions.
4. S'assurer que Lombok est bien présent dans la section `<dependencies>`.
