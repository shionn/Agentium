# findReference — comment interroger l'analyse JDT d'Eclipse

## Objectif
Trouver, dans le code (JDK + JARs utilisés + workspace), toutes les références à un type, ou à une méthode d'un type. C'est ce que fait l'éditeur "Rechercher des références" : il ne lit pas les fichiers en texte brut, mais pose une requête au **Search Engine de JDT** (`org.eclipse.jdt.core.search`), qui indexe le projet et renvoie des `SearchMatch`.

Référence d'implémentation validée (déjà existante dans un autre projet) :
`EclipseCodeNavigationTool.eclipseFindReferences()` —
`/llmpeon-parent/org.sterl.llmpeon/src/org/sterl/llmpeon/parts/tools/EclipseCodeNavigationTool.java:145-231`.

## L'outil d'analyse JDT à appeler : `SearchEngine.search`
Contrairement aux outils de fichiers (qui parcourent les `IResource`), la recherche de références passe obligatoirement par le moteur de recherche JDT. Le squelette canonique est :

```java
// 1) Construire la requête : "toutes les occurrences qui référencent ce target"
SearchPattern pattern = SearchPattern.createPattern(target, IJavaSearchConstants.REFERENCES);

// 2) Définir le périmètre de recherche (un projet ou tout le workspace)
IJavaSearchScope scope = JdtUtil.resolveScope(projectName); // → createWorkspaceScope() si null

// 3) Lancer la recherche avec les participants par défaut
new SearchEngine().search(
        pattern,
        new SearchParticipant[]{ SearchEngine.getDefaultSearchParticipant() },
        scope,
        new SearchRequestor() {
            @Override
            public void acceptSearchMatch(SearchMatch match) {
                if (matches.size() < MAX_REFERENCE_RESULTS) matches.add(match); // cap
            }
        },
        getProgressMonitor());
```

Les 5 arguments clés à retenir :
- **pattern** — `IJavaSearchConstants.REFERENCES` cible les usages d'un type/méthode, pas le texte libre (pour du texte : `TEXT`).
- **participants** — `[SearchEngine.getDefaultSearchParticipant()]` suffit ; on n'ajoute que des participants si on veut filtrer/transformer les matches.
- **scope** — `IJavaSearchScope`. Un seul projet = `createJavaSearchScope(IJavaElement[]{...})`, sinon `createWorkspaceScope()`.
- **requestor** — implémente `acceptSearchMatch(SearchMatch)`. C'est ici qu'on limite le nombre de résultats (cap).
- **monitor** — `IProgressMonitor` ; un `NullProgressMonitor` fonctionne, mais préférer le monitor du thread UI/Eclipse pour ne pas bloquer.

## Étape 1 — localiser la cible (type ou méthode) dans l'index JDT
Il faut d'abord obtenir un `IType` (ou `IMethod`) valide depuis l'index, sinon `createPattern` échoue.

```java
// Trouver le type par package + nom, optionnellement borné à un projet ouvert
Optional<IType> typeOpt = JdtUtil.findType(pkg, typeName, getProgressMonitor(), projectName);
if (typeOpt.isEmpty()) {
    return "Type not found for: " + pkg + "." + typeName; // renvoyer un message clair
}
IType type = typeOpt.get();

// Option : cibler une méthode précise plutôt que tout le type
IMethod targetMethod = findMethodByName(type, methodName);
if (targetMethod == null) {
    return "Method '" + methodName + "' not found on " + typeName;
}
IJavaElement target = methodName != null && !methodName.isBlank() ? targetMethod : type;
```

`findType(pkg, typeName, monitor, projectName)` est un wrapper JDT utilitaire qui :
- crée le `IJavaProject` via `JavaCore.create(project)` quand `projectName` désigne un projet ouvert ;
- sinon cherche dans tout l'workspace (`createWorkspaceScope()`);
- renvoie `Optional.empty()` si rien n'est trouvé.

```java
// Recherche par nom, avec wildcards R_PATTERN_MATCH / R_PREFIX_MATCH
public static List<IType> findBySearch(String pkg, String typeName, String projectName, IProgressMonitor monitor)
        throws JavaModelException {
    int matchRule = (typeName.contains("*") || typeName.contains("?"))
            ? SearchPattern.R_PATTERN_MATCH : SearchPattern.R_PREFIX_MATCH;
    new SearchEngine().searchAllTypeNames(
            pkg == null ? '*'.toCharArray() : pkg.toCharArray(),
            SearchPattern.R_PATTERN_MATCH,
            typeName.toCharArray(), matchRule,
            IJavaSearchConstants.TYPE,          // type de recherche = TYPE (ici) vs REFERENCES (pour findReference)
            resolveScope(projectName),
            new TypeNameMatchRequestor() {
                @Override
                public void acceptTypeNameMatch(TypeNameMatch match) { results.add(match.getType()); },
            },
            IJavaSearchConstants.WAIT_UNTIL_READY_TO_SEARCH, monitor);
    return results;
}

// Périmètre : un projet ouvert ou tout le workspace
public static IJavaSearchScope resolveScope(String projectName) {
    if (projectName != null && !projectName.isBlank()) {
        var project = EclipseUtil.findOpenProject(projectName);
        if (project.isPresent())
            return SearchEngine.createJavaSearchScope(new IJavaElement[]{ JavaCore.create(project.get()) });
    }
    return SearchEngine.createWorkspaceScope();
}
```

## Étape 2 — convertir chaque match en fichier + ligne
Un `SearchMatch` pointe vers un élément JDT (`IJavaElement`) et une offset. Il faut récupérer le chemin du fichier source et traduire l'offset en numéro de ligne (1-based).

```java
for (SearchMatch match : matches) {
    if (match.getElement() instanceof IJavaElement je) {
        String filePath = je.getElementName();                       // nom dans la session
        if (match.getResource() != null) filePath = JdtUtil.pathOf(match.getResource()); // chemin workspace-relatif

        String line = "";
        try {
            var src = JdtUtil.getSource(je);                          // source du compilateur unitaire
            if (src != null && match.getOffset() > 0)
                line = String.valueOf(JdtUtil.offsetToLine(src, match.getOffset())); // offset → ligne
        } catch (JavaModelException ignored) {}
        byFile.computeIfAbsent(filePath, k -> new ArrayList<>()).add(line);
    } else {
        continue; // ignore les matches sans source Java (ex: métadonnées binaire)
    }
}
```

## Fragment utilitaire complet (à adapter en `FindReferenceTool`)
Voici l'extrait exact de la méthode de référence, rétractable pour Agentium. Les helpers (`JdtUtil`, `EclipseUtil`) sont dans le projet source et reproduits ci-dessous à titre indicatif — il faut les localiser/répliquer dans Agentium ou les appeler via une couche commune.

```java
@Tool("Java: Find usages of a type, or a method when methodName is set.")
public String findReferences(String pkg, String typeName, String methodName, String projectName) {
    requireNonBlank(pkg, "package");
    requireNonBlank(typeName, "typeName");
    try {
        var typeOpt = JdtUtil.findType(pkg, typeName, getProgressMonitor(), projectName);
        if (typeOpt.isEmpty()) return "Type not found. Check your parameters.";
        IType type = typeOpt.get();

        IJavaElement target;
        if (methodName != null && !methodName.isBlank()) {
            IMethod method = findMethodByName(type, methodName);
            if (method == null) return "Method '" + methodName + "' not found on " + typeName;
            target = method;
        } else {
            target = type;
        }

        SearchPattern pattern = SearchPattern.createPattern(target, IJavaSearchConstants.REFERENCES);
        IJavaSearchScope scope = JdtUtil.resolveScope(projectName);

        var matches = new ArrayList<SearchMatch>();
        new SearchEngine().search(
                pattern,
                new SearchParticipant[]{ SearchEngine.getDefaultSearchParticipant() },
                scope,
                new SearchRequestor() {
                    @Override public void acceptSearchMatch(SearchMatch match) {
                        if (matches.size() < MAX_REFERENCE_RESULTS) matches.add(match);
                    }
                },
                getProgressMonitor());

        // ... conversion des matches en fichier+ligne comme à l'étape 2 ci-dessus ...
    } catch (Exception e) {
        throw new RuntimeException("Reference search failed: " + e.getMessage(), e);
    }
}
```

## Imports JDT nécessaires (`findReferences`)
```java
import org.eclipse.jdt.core.Flags;                 // option : vérifier les drapeaux publics/privés
import org.eclipse.jdt.core.IField;                // option : itérateurs de membres
import org.eclipse.jdt.core.IMethod;               // la méthode cible
import org.eclipse.jdt.core.IType;                 // le type cible (IJavaElement)
import org.eclipse.jdt.core.JavaCore;              // JavaCore.create(project), findType(...)
import org.eclipse.jdt.core.JavaModelException;    // jeté par les getters JDT, à gérer en try/catch
import org.eclipse.jdt.core.search.IJavaSearchConstants;   // REFERENCES / TYPE / WAIT_UNTIL_READY_TO_SEARCH
import org.eclipse.jdt.core.search.IJavaSearchScope;       // le périmètre (project/workspace)
import org.eclipse.jdt.core.search.SearchEngine;           // lance la recherche : new SearchEngine().search(...)
import org.eclipse.jdt.core.search.SearchMatch;            // un résultat de recherche
import org.eclipse.jdt.core.search.SearchParticipant;      // participants de post-traitement des matches
import org.eclipse.jdt.core.search.SearchPattern;          // crée le pattern (target, kind)
import org.eclipse.jdt.core.search.SearchRequestor;        // collecteur des matches (acceptSearchMatch)
```

## Points de vigilance
- **Toujours passer par `SearchEngine`**, pas par un parcours manuel d'`IResource` : l'indexation JDT gère la résolution multi-projet, les dépendances et le cache. Un parcours en texte serait incorrect pour des "références" réelles (héritage, implémentation d'interface, etc.).
- **Cap les résultats** dans `acceptSearchMatch` (`MAX_REFERENCE_RESULTS`) : sinon l'Eclipse peut afficher un spinner de recherche qui ne se ferme jamais et le LLM attend indéfiniment. Renvoyer "capped at N results" si atteint.
- **Gérer `JavaModelException`** partout où on appelle les getters JDT ; renvoyer un message clair plutôt qu'une stack trace au LLM.
- **Monitor** : utiliser celui du contexte Eclipse (thread UI) pour ne pas figer le plugin pendant la recherche longue. Un `NullProgressMonitor` fonctionne mais évite tout risque de blocage perceptible.
- **Scope par projet ouvert** : préférer `createJavaSearchScope(IJavaElement[]{ JavaCore.create(project) })` quand un `projectName` est fourni, pour limiter l'index parcouru et accélérer la recherche.

## Où trouver les helpers manquants dans Agentium
Agentium possède déjà une couche d'accès JDT similaire :
- `agentium.core.tool.*` — outils existants (`SearchFilesTool`, `ReadFileTool`) pour le style/code local ;
- Les patterns de recherche sont réutilisables via l'API publique `org.eclipse.jdt.core.search`.

Concrètement, avant d'écrire `FindReferenceTool.java`, il faut :
1. Vérifier s'il existe déjà dans Agentium une utilité qui expose `findType(pkg,typeName,monitor,project)` et `resolveScope(projectName)` (sinon les réimplémenter en se basant sur les extraits ci-dessus) ;
2. Implémenter `doTooling(Map<String,Object>)` selon la signature `ITool`, avec params `{package, typeName, methodName?, projectName?}` ;
3. Adapter le cap et l'affichage (chemins workspace-relatifs via `IResource.getFullPath().toPortableString()`).
