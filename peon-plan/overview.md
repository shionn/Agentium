# Plan : ResponseBuilder (liste de réponses concaténées en sortie de LlmClient)

## 1. Contexte
`LlmClient.stream()` (@file:58-62, `src/main/agentium/core/client/LlmClient.java`) est l'entrée d'appel IA OpenAI par streaming SSE. Aujourd'hui aucun objet "réponse" n'est assemblé : chaque caller reçoit des fragments `Sse` bruns à reconstituer lui-même. La logique de concaténation (texte + reasoning + tool calls) est **doublonnée et fragile** entre `Conversation.handle(Sse)` (@file:60-68, rendu UI) et `History.onDelta(Sse)` (@file:40, historique), toutes deux indexant directement la structure SSE via `.getChoices().stream()`.

Objectif : introduire un agrégat **liste de réponses concaténées**, construit au bord du client mais sans toucher au flux SSE ni à son intégration. Utilité citée par l'utilisateur : faciliter la construction de l'historique et l'appel aux outils (consommateurs non-graphiques).

**Contrainte forte (AGENTS.md + user)** :
- Ne PAS modifier le flux SSE, `Sse`, ni son intégration dans LlmClient. Le nouveau composant **coexiste** en parallèle du SSE — il ne remplace pas le rendu live.
- Le nouveau composant expose juste une méthode `onSse(Sse)` ; c'est l'utilisateur qui intègre ce composant à LlmClient (pas fait ici).

## 2. Décisions de conception
### Nommage : 2 classes, aucun clash dans le codebase (`Response`, `getResponses()` non utilisé ailleurs).
- `Response` = modèle de données d'une réponse assemblée ; porte **un seul** type actif par instance (`enum Type { REASONING, CONTENT, TOOL_CALL }`) — jamais plusieurs natures mélangées. Une `Response` = un seul concept : soit un raisonnement, soit du contenu, soit un appel d'outil. Si le type change au cours du flux → nouvelle `Response` ajoutée à la liste (jamais de remplacement).
- `ResponseBuilder` = **composant unique qui fait les deux** (décision SRP volontairement violée pour simplifier) : il decode chaque chunk SSE en une/plusieurs `Response` ET garde l'état accumulé dans un `List<Response>`, exposé via `getResponses()`. Méthode publique d'entrée : `onSse(Sse)` ; sortie : `List<Response> getResponses()`. Pas singleton, pas de `static` non justifié.

### Structure de `Response` (un type par réponse)
```java
public class Response {
    // EXACTEMENT UN champ non-null par réponse :
    private String reasoningContent;   // type = RAISONNEMENT  → seule cette ligne remplie
    private String content;            // type = CONTENU       → seule cette ligne remplie
    private ToolCall toolCall;         // type = OUTIL         → seul cet objet présent

    public enum Type { REASONING, CONTENT, TOOL_CALL }
    public Response(Type t, ...) { ... }  // constructeur par type (SRP : un type actif)
    getters + setters
}
```
- `ToolCall` : forme identique à `Sse.Choice.Delta.ToolCall` (@file:106+, id / type / function{name, arguments}) — réutilisation de la sous-forme pour ne pas dupliquer.
- Raison du découpage par type : l'historique et les outils distinguent déjà ces natures ; une réponse "tout-en-un" obligerait à des checks null en aval. Une `Response` = un seul concept, exploitable directement.

### Emplacement / responsabilité
- Nouveau package : `agentium.core.client.stream` (à côté de `Sse`) — logique d'assemblage du transport SSE appartient à la couche client/stream.
- Décision `[DONE]` : n'a PAS de flag spécial dans `Response` — la position (dernier élément du `List<Response>`) suffit comme signal de fin ; on ne crée pas d'élément fantôme pour le [DONE].
- `ResponseBuilder.onSse(Sse)` : pour chaque choix, pour chaque delta non-vide → crée une `Response` du bon type et l'ajoute à sa liste interne ; un chunk sans delta significatif (ni content/reasoning/toolCall) n'ajoute rien.
- **LlmClient inchangé** ; c'est l'utilisateur qui intègre ce composant (`new ResponseBuilder()` + `.onSse(...)`).

## 3. Architecture
```mermaid
sequenceDiagram
    participant SSE as Flux HTTP SSE (stream())
    participant RB as ResponseBuilder.onSse(Sse)   ← état interne List<Response>
    loop chaque choix, chaque delta non-vide
        alt content != null then
            RB->>RB: new Response(REASONING? NON, CONTENT, content=delta.content); ajout
        else reasoningContent != null then
            RB->>RB: new Response(REASONNING, reasoning=delta.reasoningContent); ajout
        else toolCalls present then
            RB->>RB: new Response(TOOL_CALL, call); ajout   ← 1 par id de call
        end
    end
```
- Un seul composant d'assemblage : `ResponseBuilder` tient à la fois le decoding delta→type et l'état accumulé (`List<Response>`). Découpage volontairement NON fait (SRP violé par choix) pour garder une surface minimale ; extension future = nouveau consumer appelle juste `.onSse(...)` puis `getResponses()`.
- Direction des dépendances (Clean Arch) : `ResponseBuilder` → `Sse` uniquement. Aucun lien vers UI/historique/outils ; agrégateur de transport neutre, réutilisable par qui que ce soit en aval.

## 4. Fichiers / packages affectés
- **Nouveau** : `/Agentium/src/main/agentium/core/client/stream/Response.java` (POJO, un type actif par instance + `enum Type`).
- **Nouveau** : `/Agentium/src/main/agentium/core/client/stream/ResponseBuilder.java` (`List<Response> getResponses()`, `onSse(Sse)` decode + accumule).
- Changements : **aucun** fichier existant modifié (LlmClient, Sse, ChatService, History, Conversation intouchés — l'utilisateur gère l'intégration).
- Tests : `/Agentium/src/test/agentium/core/client/stream/ResponseBuilderTest.java` (unique fichier, tous les scénarios dans un seul composant).

## 5. Règles & contraintes
- **SRP volontairement relâché** pour `ResponseBuilder` (décision user) ; `Response` reste pur modèle de données. Justification documentée : simplifier la surface d'intégration au prix d'un agrégateur plus gros.
- Indentation par tabulations (`\t`) uniquement ; code proprement indenté avant `eclipseWriteFile`.
- Pas de `static` non justifié.
- Couverture de branches : chaque branche (delta.content null vs non-null, reasoning_content absent, toolCalls null/absente, delta vide sans [DONE], changement de type) testée ET assertée — au moins un test par chemin avec assertion du résultat attendu.
- Mockage via Fake (sous-classe) ; pas de reflection. Fabriquation en mémoire des `Sse` (`new Sse()` + setters Gson strict compatibles `SseParser`) : aucun appel réseau dans la logique testée → pas besoin de `FakeHttpUrlConnectionBuilder`.

## 6. BDD / Acceptance — tests unitaires (`ResponseBuilderTest.java`)
Tous non-liés à un UC existant (nouvelle fonctionnalité). ID : *(feature Response/ResponseReader)*. Appeler `.onSse(...)` puis inspecter `getResponses()`.

1. **testOnSseContentChunk** — GIVEN event delta.content="Bonjour", reasoning_content=null, WHEN onSse, THEN getResponses() == [Response(CONTENT, content="Bonjour")] ; l'élément a reasoningContent==null et toolCall==null (assertion exacte sur type + contenu).
2. **testOnSseReasoningChunk** — GIVEN delta.reasoningContent="Réfléchis", content=null, WHEN onSse, THEN getResponses() == [Response(REASONING, reasoningContent="Réfléchis")], content==null → branche "reasoning sans content".
3. **testOnSseToolCallChunk** — GIVEN delta.toolCalls=[{id:"c1", name:"readFile", arguments:"{\"p\":\"x\"}"}], WHEN onSse, THEN getResponses() == [Response(TOOL_CALL)] avec toolCall.id/call/read/arguments == valeurs → branche "toolCalls non-null".
4. **testOnSseIgnoresEmptyDelta** — GIVEN event delta null / content+reasoning+toolCalls tous absents (et PAS de [DONE]), WHEN onSse, THEN getResponses() reste vide (aucune Response créée) → branche "delta vide/absent".
5. **testOnSseSingleChoiceOnlyInPractice** — GIVEN un event avec `choices` à un seul élément (cas réel observé), WHEN onSse, THEN une seule Response est produite par delta non-vide ; si plusieurs choix étaient présents, on ne traite pas en double → assertion size==1.
6. **testOnSseAccumulatesMixedResponses** — GIVEN chunks successifs content="A", reasoning="R", toolCall c1, WHEN onSse appelé par chunk, THEN getResponses() == [CONTENT(A), REASONING(R), TOOL_CALL(c1)] (size==3 + type/contenu de chacun).
7. **testOnSseAppendsNewResponseWhenTypeChanges** — GIVEN content="A" puis reasoning="R", WHEN onSse, THEN le changement de type crée une NOUVELLE Response dans la liste (size==2), sans remplacer l'élément précédent → branche "type change → nouvelle réponse".
8. **testOnSseSkipsEmptyChunks** — GIVEN chunk vide entre deux chunks texte ("A" ... "" ... "B"), WHEN onSse, THEN le chunk vide n'ajoute rien (size==2, ordre préservé) → branche "chunk sans delta significatif".

Assertions strictes (type via enum, contenu exact, taille de liste). Nommer les IDs ci-dessus dans l'increment.

## 7. Stratégie de tests
- Emplacement unique : `ResponseBuilderTest.java` — un seul composant testé en un seul fichier (cohérent avec le découpage en une seule classe au lieu de Reader/Builder séparés).
- Fabriquation en mémoire des `Sse` directement ; déterministe, aucune dépendance thread/OS/timeout → 100% couvrable sans injections temporelles.

## 8. Questions ouvertes
- **Résolu** : `[DONE]` n'a pas de flag spécial — la position (dernier élément du `List<Response>`) suffit comme signal de fin ; on ne crée pas d'élément fantôme pour le [DONE].
- **Confirmé** : une `Response` = un seul type actif (REASONING / CONTENT / TOOL_CALL) ; changement de type → nouvelle Response. Décision prise par l'utilisateur.
- **Confirmé** : SRP relâché volontairement — `ResponseBuilder` unique fait decoding + accumulation, expose `getResponses()`. Décision prise par l'utilisateur.
- **Open** : Gérer plusieurs choix (`choices`) par event — aujourd'hui il n'y en a qu'un, mais si un jour il y en a plusieurs, itère-t-on tous ou on garde le premier ? (Défaut plan : ne pas traiter en double ; comportement multi-choice non spécifié car cas non observé.)
- **Open** : Ne rien modifier dans les fichiers existants = le plan s'arrête à la conception des 2 classes + tests. L'utilisateur confirme qu'on livre uniquement `Response`, `ResponseBuilder` + leurs tests, sans intégrer encore à LlmClient (intégration réservée à l'utilisateur).
