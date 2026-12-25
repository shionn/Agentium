# Contexte de session — incident SSE « keep-alive » résolu

> Fichier de passation de contexte. Remplace l'ancien `SESSION.md` (session outils
> fichiers `DeleteFile`/`MoveFile`, dont tout l'essentiel est fusionné dans `TODO.md`).
> Date : session où l'incident « erreur silencieuse » s'est reproduit et résolu.

## 📦 État du projet

Agentium est un plugin Eclipse (E4, Bndtools) : agent IA dans l'éditeur, avec
modes **Ask / Agent / Plan**, prompts dans `META-INF/` (`system.prompt.md` unifié +
`{mode}.user.prompt.md`), outils déclarés dans l'enum `Tool`
(`src/main/agentium/core/tool/Tool.java`).

Outils implémentés (enum `Tool`) : `DeleteFile`, `EditFile`, `FindReferences`,
`GrepFiles`, `ListProject`, `MoveFile`, `ReadFile`, `SearchFiles`, `WriteFile`, `WritePlan`.

## ✅ Travail de la session

1. **Vérification du correctif « exception avalée »** dans `LlmClient#stream` :
   plus de `catch { e.printStackTrace(); }`, l'exception se propage,
   `currentConnection = null` dans un `finally`. Chaîne validée :
   `LlmClient` → `ChatService#chat` → `ChatView#runChat` → `conversation.postError(ex)`.

2. **L'incident s'est reproduit et le correctif a fait ses preuves** : au lieu de
   l'UI muette, l'erreur est apparue dans la conversation :
   ```
   invalide data <:> java.io.IOException: invalide data <:>
       at agentium.core.model.response.sse.SseParser.parse(SseParser.java:32)
       at agentium.core.model.response.sse.SseReader.read(SseReader.java:23)
       at agentium.core.client.LlmClient.stream(LlmClient.java:98)
       ...
   ```

3. **Cause racine identifiée** : llama.cpp envoie des lignes de **keep-alive SSE**
   (`:` seules, ou `: commentaire`) pendant le prompt processing, avant le premier
   token. `SseReader` ne skipait que les lignes vides ; `SseParser#parse` levait
   donc une `IOException("invalide data <:>")` sur la première ligne `:`.
   - Ancien comportement : exception avalée par `printStackTrace` → UI muette
     (c'était L'INCIDENT initial, pas un timeout socket !).
   - Nouveau comportement : l'exception remonte et s'affiche → bug visible, diagnostic possible.

4. **Correctif appliqué** :
   - `SseParser` : nouvelle méthode `isComment(String)` (ligne commençant par `:`).
   - `SseReader#read` : skippe les lignes vides **et** les lignes commentaire avant
     de parser ; le `System.out.println(line)` de debug a été supprimé au passage.
   - Tests de régression ajoutés :
     - `SseParserTest#testIsComment_keepAliveLine`
     - `SseReaderTest` (nouvelle classe) : skip keep-alive, keep-alive seuls → null,
       mélange lignes vides/commentaires, `[DONE]`, données invalides → toujours exception.

## 🔎 Leçon apprise

L'incident « coupure silencieuse à ~30 s » n'était **pas** un `SocketTimeoutException` :
c'était le keep-alive `:` de llama.cpp qui faisait planter le parser SSE, et l'exception
était avalée par `LlmClient#stream`. Les deux correctifs (propagation d'exception +
skip des commentaires SSE) ensemble règlent le problème. La vérification de
`agentium.readTimeoutMs` reste une bonne pratique mais n'était pas la cause.

## 📐 Rappels de conventions

- Code, commentaires, identifiants, docs de code : **anglais**. Conversations avec l'utilisateur : **français**.
- Paths des outils : toujours workspace-relative (`/Project/subfolder/file.ext`), lus via `ParameterReader`.
- Erreurs d'outils : `throw new ToolExecutionException("...")` ; return = message de succès uniquement.
- Chaque nouveau outil : classe dans `core/tool/` + enregistrement dans l'enum `Tool` +
  `getModes()` restrictif (Agent pour toute écriture destructive).

## ⏳ Suite

Voir `TODO.md` — points restants : `ToolTest#testToolRequiredParameters`, injection des
tools dans `RequestBuilder`, mise à jour de `Prompt.md`, fonctionnalités demandées
(skills, persistance d'historique, bouton Compresser), backlog `ReadProjectProblems`.