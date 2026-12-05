# Inventory des Outils Eclipse

Ce document répertorie les capacités et spécifications techniques des outils d'interaction avec le workspace Eclipse.

## 🛠️ Édition de fichiers : `eclipseWriteFile`
L'outil principal pour modifier ou créer du contenu dans le projet.

**Localisation source :** `org.sterl.llmpeon.parts.tools.EclipseWorkspaceWriteFileTool`
## 📦 Récupération native d'objets Eclipse (sans EclipseUtil)

Voici comment accéder aux objets fondamentaux via l'API officielle d'Eclipse :

### 1️⃣ **Workspace Root** (`IWorkspaceRoot`)
```java
// Obtenir le workspace racine du projet en cours
IWorkspaceRoot root = ResourcesPlugin.getWorkspace().getRoot();
// Ou via IProjectManager si besoin
IWorkspaceRoot root = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage().getRoot();
```

### 2️⃣ **Projet** (`IProject`)
```java
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;

// Par nom de projet connu
IProject project = ResourcesPlugin.getWorkspace().getRoot().getProject("nomDuProjet");

// Ou via un projet actif (si vous savez lequel est ouvert)
IProject[] activeProjects = ResourcesPlugin.getWorkspace().getRoot().getProjects();
IProject currentProject = activeProjects[0]; // Premier projet ouvert

// Vérifier si existe
boolean exists = project.exists();
```

### 3️⃣ **Résolution de chemin → IResource** (le plus complexe)
```java
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.ResourcesPlugin;

IProject project = ResourcesPlugin.getWorkspace().getRoot().getProject("monProjet");
String workspaceRelativePath = "/monProjet/src/main/Agentium.java"; // Chemin relatif au workspace

// Convertir le chemin de String vers IPath
IPath path = pathStringToIPath(workspaceRelativePath); 

try {
    // Récupérer la ressource (fichier ou dossier) via son chemin
    IResource resource = project.getFile(path);
    
    // Ou directement depuis le workspace root
    IWorkspaceRoot root = ResourcesPlugin.getWorkspace().getRoot();
    IPath fullPath = root.getFullPath(pathStringToIPath(workspaceRelativePath));
    IResource resource = root.getResource(fullPath);
    
    if (resource == null) {
        throw new IllegalArgumentException("Ressource non trouvée : " + pathStringToIPath(workspaceRelativePath));
    }
} catch (CoreException e) {
    // Le chemin ou le projet ne sont pas valides
    throw new RuntimeException("Erreur accès workspace", e);
}
```

### 4️⃣ **Fichier** (`IFile`)
```java
import org.eclipse.core.resources.IFile;

// Si IResource est un fichier (vérification de type)
if (resource instanceof IFile) {
    IFile file = (IFile) resource;
    
    // Vérifier si c'est bien un fichier (et pas un dossier vide)
    if (!file.exists() || !file.getType().equals(IResource.FILE)) {
        throw new IllegalArgumentException("Ce n'est pas un fichier valide");
    }
    
    // Maintenant vous avez votre IFile !
    String content = file.readString(); // Lecture contenu
    file.write(content, monitor);       // Écriture dans le workspace
}
```

### 5️⃣ **Thread UI obligatoire** (`IPlatformUI.run(true)`)
C'est ici que ça se complique : beaucoup d'opérations Eclipse doivent être lancées dans le thread UI.

```java
import org.eclipse.ui.PlatformUI;
import org.eclipse.jface.operation.IRunnableWithProgress;

// Pour les opérations sensibles au thread (sauvegarde, accès éditeur)
PlatformUI.getWorkbench().getActiveWorkbenchWindow()
    .getActivePage()
    .run(true, false, new IRunnableWithProgress() {
        public void run(IProgressMonitor monitor) {
            try {
                // Vos opérations Eclipse ici (saveEditor, getOpenFile, etc.)
                IEditorPart editor = ...;
                editor.save();
            } catch (CoreException e) {
                throw new RuntimeException(e);
            }
        }
    });

// Pour les accès immédiats (IWorkspaceRoot, projets) - souvent ok hors UI
IWorkspaceRoot root = ResourcesPlugin.getWorkspace().getRoot();
```

---

## 🔄 Synthèse du flux natif sans EclipseUtil

```java
// 1. Obtenir le workspace root (hors thread UI généralement OK)
IWorkspaceRoot root = ResourcesPlugin.getWorkspace().getRoot();

// 2. Trouver le projet par nom
IProject project = root.getProject("nomDuProjet");
if (!project.isOpen()) {
    // Ou trouver un projet ouvert :
    for (IProject p : root.getProjects()) {
        if (p.isOpen()) project = p; break;
    }
}

// 3. Convertir chemin String → IPath
IPath path = pathStringToIPath("/projet/chemin/fichier.txt");

// 4. Récupérer IResource via le projet et IPath
IResource resource = project.getFile(path); // Peut lancer CoreException !

// 5. Vérifier si c'est un fichier valide
if (!(resource instanceof IFile) || !resource.exists()) {
    throw new IllegalArgumentException("Fichier introuvable");
}
IFile file = (IFile) resource;

// 6. Écrire le fichier
file.write(content, new NullProgressMonitor()); // Ou getProgressMonitor() si monitor actif

// NOTE : Si vous devez accéder à l'éditeur ou faire saveEditor → utilisez run(true, ...)
```

---

## ⚠️ Contraintes importantes

1. **Multi-threading :** Les opérations sur `IFile` sont généralement thread-safe, mais l'accès aux éditeurs et à certains éléments UI doivent se faire dans le thread UI (`PlatformUI`).

2. **Exceptions CoreException :** La plupart des accès au workspace peuvent lever `CoreException`. Il faut toujours les catch ou déclarer comme tel.

3. **Noms de projet :** Les projets ont des noms uniques dans le workspace. S'ils ne sont pas connus à l'avance, il faut faire un parc des projets (`root.getProjects()`).

4. **Chemins :** Eclipse utilise `IPath` (pas `java.nio.file.Path`). Une conversion est nécessaire.

C'est beaucoup plus complexe que `EclipseUtil` qui cache tout ça derrière une API simple !

### Spécifications techniques :
- **Action :** Écriture complète (overwrite) ou création de fichier avec génération automatique des répertoires parents manquants.
- **Gestion du Workspace :** Utilise les API Eclipse pour garantir que le cache de l'IDE est instantanément mis à jour après l'écriture.
- **Encodage :** UTF-8 systématique.
- **Contraintes Agentium :** 
    - Ne reformate jamais le code (respect strict des tabulations/espaces fournies par l'agent).
    - Accepte uniquement les chemins relatifs au workspace (ex: `/Agentium/...`). Les chemins absolus sont rejetés pour éviter la pollution du système de fichiers.

### Cas d'usage fréquents :
- Création de nouveaux fichiers de configuration ou de tests.
- Mise à jour des documents dans `docs/` lors de l'évolution du SOLL.
- Écriture de code source après validation d'un plan par le PO (Jon).

## 📋 Autres outils Workspace clés
- **`eclipseReadFile`** : Lecture complète d'un fichier avec détection automatique du charset.
- **`eclipseGrepFiles`** : Recherche textuelle multi-fichiers (recherche rapide pour analyse de contexte).
- **`eclipseSearchFiles`** : Recherche par nom ou wildcard (pattern matching) dans l'arborescence.
- **`eclipseBuildProject` / `eclipseRunJavaTests`** : Exécution des tâches Maven via le moteur Eclipse.

---
*Note : Pour toute modification de ces outils, se référer aux ADRs correspondants et à la spécification générale dans `docs/OPEN-AI.md`.*


## 🔧 Analyse Technique - Framework Eclipse

### API Core utilisées :

| Classe | Package | Rôle |
|--------|---------|------|
| `IProject` | `org.eclipse.core.resources` | Représentation d'un projet dans le workspace |
| `IWorkspaceRoot` | `org.eclipse.core.resources` | Racine du workspace pour la navigation dossiers/fichiers |
| `IFile` | `org.eclipse.core.resources` | Fichier du workspace (abstraction couche données) |
| `IResource` | `org.eclipse.core.resources` | Abstraction unifiée fichiers/dossiers/workspace |
| `getProgressMonitor()` | API Eclipse | Monitoring des opérations long-running |

### Mécanismes atomiques critiques :

1. **Résolution de chemins** (L.9, 164) : 
   - `EclipseUtil.resolveInEclipse(filePath, currentProject)` → transforme le chemin relatif en `IResource`
   - Gère 3 cas : projet ouvert explicitement / projet actif actuel / chemin standard

2. **Écriture via IFile** (L.156-162) :
   - Délègue à `IoUtils.writeProjectFile()` pour écrire dans le contexte workspace
   - Garantit la cohérence avec le cache interne Eclipse, pas l'écriture brute disque

3. **Gestion des parents** (L.284-290) :
   - `root.getFolder(parentPath)` → navigation arborescence workspace
   - `IoUtils.ensureFolders()` → création dossiers parents atomique

4. **Déplacement/Copie** (L.237, 271) :
   - `resource.move(destPath, IResource.KEEP_HISTORY, monitor)` → déplacement avec historique version
   - `resource.copy(destPath, IResource.KEEP_HISTORY, monitor)` → copie avec historique

5. **Suppression sécurisée** (L.304-308) :
   - Essai `IResource.KEEP_HISTORY` → fallback `IResource.FORCE` en cas d'échec blocage

### Architecture globale Eclipse :

```
Workspace Root (IWorkspaceRoot)
  ├── Project (IProject)
  │     └── Resource (IResource)
  │          ├── File (IFile - écriture atomique)
  │          └── Folder (récursif)
```

**Garantie clé :** Toutes les opérations passent par `IResource` et utilisent `getProgressMonitor()` pour maintenir la cohérence avec le cache interne d'Eclipse.

---

## 📦 EclipseUtils - Framework personnalisé ?

**Non, ce n'est PAS du framework Eclipse standard.**

`EclipseUtil` est une classe **customisée** par le projet LLM Peon (`org.sterl.llmpeon.parts.shared.EclipseUtil`). Elle ne fait pas partie de `org.eclipse.core.*` ou `org.eclipse.ui.*`.

### Ce qu'elle fait (basé sur les appels dans le code) :
- `EclipseUtil.getOpenEditor()` → Récupère l'éditeur actuellement ouvert
- `EclipseUtil.getOpenFile()` → Retourne le fichier actuellement en vue
- `EclipseUtil.runInUiThread(...)` → Execute du code sur le thread UI d'Eclipse (nécessaire car Eclipse est multi-threadé)
- `EclipseUtil.resolveInEclipse(...)` → Résolution de chemins workspace vers `IResource`
- `EclipseUtil.findOpenProject(...)` → Trouve le projet contenant un chemin donné
- `EclipseUtil.isExistingProject(...)` → Vérifie si un projet existe dans le workspace
- `EclipseUtil.await(...)` → Bloque jusqu'à ce que la tâche UI soit terminée
- `EclipseUtil.UI_CALL_TIMEOUT` → Constante de timeout pour les appels UI

### Pourquoi cette couche ?

Eclipse impose des contraintes strictes :
1. **Multi-threading :** Les opérations sur le workspace ne peuvent pas toutes se faire depuis n'importe quel thread.
2. **UI Thread obligatoire :** Certains accès (comme `saveEditor`, `getOpenEditor`) doivent absolument se faire dans le thread UI d'Eclipse.
3. **Timeouts :** L'utilisateur attend des réponses, donc les appels synchrones longs sont évités avec des timeouts configurables.

`EclipseUtil` cache ces contraintes derrière une API simple pour que les outils (`eclipseWriteFile`, etc.) puissent fonctionner sans se soucier de l'architecture complexe d'Eclipse.

**Localisation source :** `/llmpeon-parent/org.sterl.llmpeon/src/org/sterl/llmpeon/parts/shared/EclipseUtil.java`

---