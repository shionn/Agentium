# Agentium — Contexte consolidé (progression)

Dossier `contexts/` : notes durables de la session, mises à jour au fur et à mesure. À versionner dans le dépôt.

## État du projet
- **Plugin Eclipse RCP Java** (`pde-plugin`, nature OSGi). JDK21. Pas de Maven/Tycho (abandonné — compilation Tycho trop fragile). Autorité build = `eclipseReadProjectProblems` ("No problems") + `eclipseBuildProject`.
- **API cible : Ormith** (OpenAI-compatible) → le texte IA arrive en streaming SSE, émis dans deux champs distincts du delta : `reasoning_content` (le "thinking", affiché d'abord) puis `content` (la réponse). Ormith n'émet jamais de texte dans `content` pendant la phase reasoning.
- **Chat fonctionnel** : streaming token-par-token + bouton Stop qui coupe le socket HTTP via `.disconnect()` sur un `HttpURLConnection` volatile (`currentConnection`). Historique conservé même si stream interrompu (tokens partiels gardés).

## Bugs trouvés & corrigés — LlmClient.java :: contentDelta()
- **Symptôme** : l'utilisateur ne voit QUE la phase "thinking" (reasoning_content), jamais la réponse qui suit. Exemple reproduit : message utilisateur "bonjour" → affichage s'arrête après le reasoning, aucun contenu final.
- **Racine du bug** (LlmClient.java, méthode `contentDelta()` de l'inner class `StreamingEvent`) : la concaténation conditionnait l'ajout de `content` à `!sb.isEmpty()`, c'est-à-dire « seulement si le reasoning est déjà présent dans CE chunk ». Ormith émet la phase réponse dans des chunks SANS `reasoning_content` → `sb` vide au départ du chunk → la condition échoue → tout le `content` (la vraie réponse) était jeté. Seule la phase reasoning s'affichait, d'où le symptôme exact.
- **Fix** : supprimer la garde `&& !sb.isEmpty()` ; concaténation directe de `content` quand il est présent. Le reasoning déjà affiché dans les chunks précédents reste en tête (via le tampon `iaText` de ChatView), puis vient la réponse chunk par chunk. Commentaire explicatif ajouté sur la phase réponse cross-chunk.
- **Vérification** : build Agentium clean (`eclipseBuildProject`, seul warning restant = dépréciation préexistante `URL(String)` L103, sans rapport). `eclipseReadProjectProblems` → "No problems".

## Leçons & conventions opérationnelles Agentium
- **Edits incrémentaux dangereux sur ce projet** — `eclipseReplaceLines`/edits par ligne décalent les numéros et peuvent injecter du code au milieu des méthodes (corrosion observée plusieurs fois, dont une duplication de variable locale). En cas de chaos : réécrire le fichier en entier via `eclipseWriteFile`.
- **Attention à ne pas dupliquer** — après un replace ciblé, relire les lignes adjacentes et re-vérifier (`eclipseReadProjectProblems`) : j'ai d'abord créé un "Duplicate local variable content" en réintroduisant une déclaration existante ; corrigé en supprimant la ligne doublonnée.
- **Compilation : UNIQUEMENT via Eclipse** — jamais `javac`/shell (JDK25 vs JDK21 projet, écriture ailleurs). Autorité = `eclipseReadProjectProblems` ("No problems") + build Eclipse.
- **Désynchronisation Eclipse↔disque** — chemins relatifs au workspace (`/Agentium/...`, jamais `/home/`). Shell autorisé pour curl (lecture seule), interdit pour l'édition de fichiers.
- `Bundle.getBundleId()` retourne un `long` → wrapper OBLIGATOIRE en `String.valueOf(...)`.
