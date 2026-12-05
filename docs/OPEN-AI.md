function
---

## 📋 Résumé des valeurs raisonn**`reasoningEffort`**

### Domaines de valeurs pour `reasoningEffort` (OpenAI o1/o3)**

| Valeur | Niveaux d'effort | Description | Quand l'utiliser |
|--------|------------------|-------------|------------------|
| (null/omise) | Auto (basé sur modèle) | L'API choisit le niveau par défaut | Par défaut, sans configuration explicite |
| `none` | Désactivé | Pas de reasoning approfondi | Modèles non-o1, ou tâches simples |
| `low` | Bas effort | Reasoning léger pour les questions basiques | "Quel est 2+2 ?", tâches triviales |
| `medium` | Effort moyen | Pour des problèmes modérés | Code standard, explications techniques |
| `high` | Effort élevé | Pour les problèmes complexes | Débogage complexe, architecture système |
| `xhigh` | Effort extrême | Maximum d'effort de raisonnement | Problèmes mathématiques profonds, preuves |

### Mapping vers ReasoningSummary**

```java
// Seulement utilisé si reasoningEffort est défini !
if (effort != null) {
    b.reasoningEffort(ReasoningEffort.of(effort))
     .reasoningSummary(Reasoning.Summary.DETAILED);  // ← Always DETAILED when effort is set
}
```

### Valeurs possibles pour `reasoningSummary`**

~~~
| Valeur | Description | Exemple de sortie |
|--------|-------------|------------------|
| (null/omise) | Désactivé | Le reasoning n'est pas retourné |
| `detailed` | Détails complets dans la réponse | `"I'm thinking: Let me analyze the Java code..."` |
| `concise` | Résumé succinct | "Analyse terminée" |
~~~

**Note**: langchain4j mappe automatiquement les valeurs via `ReasoningEffort.Known` et `Reasoning.Summary`.

---

## 🔄 Workflow complet Agentium (LlmClient)**

### Séquence typique pour une requête**

```mermaid
sequenceDiagram
    participant PO as Peon Owner<br/>(docs/OPEN-AI.md)
    participant Plan as Da Thinka<br/>(Plan tool)
    participant Dev as Da Mek<br/>(Dev agent)
    participant Client as LlmClient.java
    participant Config as LlmConfig
    participant AI as OpenAI API
    
    Note over PO: 1. Docs sont la source de vérité (SOLL)
    
    PO->>Plan: Define spec → docs/OPEN-AI.md (❌ specified)
    Plan->>Dev: Build increment with tests ✅ BDD
    Dev->>Client: Generate LlmClient.java implementing spec
    
    Note over Client: 2. Runtime : Config + Tools
    
    Config->>Client: .buildModel() ← Builder pattern immutable
    AI-->>Client: ChatResponse avec chunks ou final
    
    alt Streaming
        AI-->>Client: onStreamingChunk(chunk)
        Client->>UI: Afficher en temps réel
    else Batch
        AI-->>Client: ChatResponse complet
        Client->>UI: Afficher message
    end
    
    Note over PO: 3. Review & ✅ Done (lintDocsAndTests)
```

### Points de vérification critiques**

~~~
| Étape | Vérification | Référence |
|-------|--------------|-----------|
| **BuildModel** | baseUrl + apiKey + modelName valides | OPEN-AI.md §1 |
| **RequestParams** | reasoningEffort si mc.getThink() non-blanc | OPEN-AI.md §5 |
| **Tools injection** | ToolSpecification.builder() name/desc/schema | OPEN-AI.md §3 |
| **Messages** | SystemMessage en premier, tool_response avec call_id | OPEN-AI.md §2 |
| **Streaming** | PartialToolCall pour outils en temps réel | langchain4j docs |
| **Review** | lintDocsAndTests sur docs/OPEN-AI.md + tests | Règle 5 de Jon |
~~~

# OpenAI Chat Completions API Specification
Version: 2026-12-05
Base URL: https://api.openai.com/v1/chat/completions
HTTP Method: POST

---

## §1 Request Format — `POST /v1/chat/completions`

### Endpoint

```http
POST https://api.openai.com/v1/chat/completions
Authorization: Bearer YOUR_API_KEY
Content-Type: application/json
```

### Body Schema (JSON)

```json
{
  "model": string,                      // Obligatoire (ex: "gpt-4o", "o1", "o3-mini")
  "messages": Array[Message],           // Obligatoire (≥ 1 message)
  "temperature": number,                // Optionnel [0.0, 2.0], default 1.0
  "top_p": number,                      // Optionnel (nucleus sampling), default 1.0
  "max_tokens": integer,                // Optionnel (> 0 = limite, 0 = sans limite), default auto
  "frequency_penalty": number,          // Optionnel [-2.0, 2.0], default 0.0
  "presence_penalty": number,           // Optionnel [-2.0, 2.0], default 0.0
  "stream": boolean,                    // Optionnel [false, true], default false
  "tools": Array[ToolDefinition],       // Optionnel (voir §3)
  "tool_choice": ToolChoice,            // Optionnel ("auto", "none", {"type":"function",...})
  "response_format": ResponseFormat,    // Optionnel (JSON mode: {"type":"json_object"})
  "reasoning_effort": string,           // OpenAI o1/o3 only: null|"low"|"medium"|"high"|"xhigh"
  "top_logprobs": integer,              // Optionnel pour debug
}
```

### Validation client-side avant envoi

| Paramètre | Contrainte |
|-----------|------------|
| `model` | Non vide, connu (gpt-4o, o1, etc.) |
| `messages` | Liste ≥ 1, ordre: system → user/assistant/tool_response |
| `temperature` | ∈ [0.0, 2.0] si fourni |
| `max_tokens` | > 0 ou 0 (sans limite) |
| `stream` | boolean valide |

---

## §2 Message Structure — `messages` Array

### Format JSON (rôle → type)

| Role | Type | Position typique | Contenu |
|------|------|------------------|---------|
| `system` | système | **En premier** | Instructions, contexte global, règles de comportement |
| `user` | utilisateur | Après system/assistant/tool | Texte, images (base64), fichiers |
| `assistant` | assistant | Après user/system | Réponse texte + optional `tool_calls` (avant exécution) |
| `tool_response` | outil | Après assistant avec `tool_calls` | Résultat de l'exécution d'un outil |

### Schema Message

```json
{
  "role": "system"|"user"|"assistant"|"tool",
  "content": "string" | Array[ContentPart],
  "tool_call_id": string,           // Obligatoire pour tool_response
  "name": string                    // Optionnel (rare, outil externe)
}
```

### Schema Content Part (array mixte)

```json
{
  "type": "text" | "image_url" | "document",
  "text": string,                      // Pour type="text"
  "image_url": {                       // Pour type="image_url"
    "url": "data:image/jpeg;base64,...",
    "detail": "auto"|"low"|"high"     // Optionnel (GPT-4V)
  },
  "document": {                        // Pour type="document"
    "file_id": string                  // Ou file_name + context
  }
}
```

### Exemple: Conversation complète avec outil

```json
[
  // 1. Contexte système (UNIQUE au début)
  {"role":"system","content":"Tu es un assistant technique Java. Utilise readFile pour le code."},
  
  // 2. Question utilisateur
  {"role":"user","content":"Quel est le SRP ?"},
  
  // 3. Assistant PLANIFIE (tool_calls) — pas d'exécution ici
  {"role":"assistant",
   "content":"Je vais lire le fichier...",
   "tool_calls":[
     {
       "id":"call_abc123",
       "type":"function",
       "function":{
         "name":"readFile",
         "arguments":"{\"path\":\"/Agentium/docs/OPEN-AI.md\"}"
       }
     }
   ]},
  
  // 4. Réponse de l'outil (tool_response) — après exécution client-side
  {"role":"tool","tool_call_id":"call_abc123",
   "content":"// contenu du fichier..."},
  
  // 5. Assistant répond avec le résultat
  {"role":"assistant","content":"Le SRP est : Single Responsibility Principle..."}
]
```

### Règles critiques

- **Système doit être en premier** : sinon erreur `messages[0].role must be 'system'`
- **tool_response nécessite tool_call_id** : correspond exact au `id` du `tool_calls[n].id` précédent
- **Order matters** : system → user/assistant → (tool_calls ou text) → tool_response → assistant/text

## 3️⃣ Structure `tools` — Détails complets

---

---

## 3️⃣ Structure `tools` — Détails complets

### Format attendu (JSON Schema)

```json
[
  {
    "type": "function",
    "function": {
      "name": "nom_de_loutil",                  // ← Obligatoire (snake_case recommandé)
      "description": "Description claire du but de l'outil. L'AI l'utilise pour choisir quand l'appeler.",  // ← Obligatoire
      "parameters": {                           // ← Schéma JSON Schema (OpenAPI 3.0)
        "type": "object",
        "properties": {                         // ← Map: nom_paramètre → schéma
          "path": {
            "type": "string",
            "description": "Chemin du fichier à lire"
          },
          "maxTokens": {
            "type": "integer",
            "description": "Nombre maximal de tokens (0 = sans limite)",
            "minimum": 0,
            "maximum": 4096
          }
        },
        "required": ["path"],                  // ← Liste des champs obligatoires (optionnel)
        "additionalProperties": false          // ← strict: ne pas accepter de champs extra
      }
    }
  }
]
```

### Types de `type` (exhaustif)**

~~~
| Valeur | Description | langchain4j support | Agentium |
|--------|-------------|---------------------|----------|
| `function` | Fonction utilisateur définie par le client | ✅ Oui | ✅ Implémenté |
| `code_interpreter` | Exécution de code Python (DALL-E 3 uniquement) | ⚠️ Partial (langchain4j ne l'implmente pas) | ❌ Non implémenté |
~~~

### Structure `function` — Sous-champs obligatoires**

~~~
| Champ | Type | Obligation | Description | Exemples valides |
|-------|------|------------|-------------|------------------|
| `name` | string | ✅ **Obligatoire** | Nom de la fonction (sans espaces, snake_case recommandé pour éviter les échappements) | `readFile`, `executeCommand`, `getWeather` |
| `description` | string | ✅ **Obligatoire** | Description claire du but de l'outil. L'AI utilise cette description pour décider quand l'appeler. | "Lit un fichier Java du projet et renvoie son contenu", "Exécute une commande shell avec confirmation" |
~~~

### Structure `function.parameters` — Objet JSON Schema (OpenAPI 3.0)**

~~~
| Champ | Type | Obligation | Description |
|-------|------|------------|-------------|
| `type` | string | ✅ Obligatoire | Toujours `"object"` pour les paramètres d'outil |
| `properties` | object/map | ✅ Obligatoire | Map: `{ "nom_paramètre": { "schema": {...}, "description": "..." } }` |
| `required` | array<string> | ⚠️ Optionnel (si absent = tous optionnels) | Liste des paramètres obligatoires. Ex: `["path", "maxTokens"]` |
| `additionalProperties` | boolean | ⚠️ Optionnel | `false` = strict (rejet de champs non définis). `true` ou omis = permissif |
~~~

### Types valides pour les propriétés des paramètres**

#### 1. Champs scalaires simples

~~~
| Type | Description | Exemple complet avec contraintes |
|------|-------------|----------------------------------|
| `string` | Texte simple (texte, URL, chemin) | ```{"type":"string","description":"Chemin du fichier","minLength":3,"maxLength":500,"pattern":"^\\p{JavaLetter}+"}``` |
| `integer` | Nombre entier | ```{"type":"integer","description":"Nombre de tokens","minimum":0,"maximum":4096}``` |
| `number` | Float/double | ```{"type":"number","description":"Progrès (0-1)","minimum":0,"maximum":1}``` |
| `boolean` | Booléen | ```{"type":"boolean","description":"Activer le mode debug"}``` |
~~~

#### 2. Champs complexes

~~~
| Type | Description | Exemple complet |
|------|-------------|-----------------|
| `array` | Tableau d'éléments | ```{"type":"array","description":"Liste de tags","items":{"type":"string"},"minItems":1,"maxItems":10}``` |
| `object` | Objet imbriqué (n'importe quel schéma) | ```{"type":"object","properties":{"config":{"type":"object","properties":{"debug":{"type":"boolean"}}}}}``` |
~~~

### Contraintes optionnelles par type**

~~~
| Type | Contraintes supportées | Exemple |
|------|------------------------|---------|
| string | `minLength`, `maxLength`, `pattern` (regex ECMAScript/Java) | `"minLength": 3`, `"pattern": "^[a-zA-Z0-9_]+$"` |
| integer | `minimum`, `maximum`, `multipleOf` | `{ "minimum": 0, "maximum": 100 }` |
| number | `exclusiveMinimum`, `exclusiveMaximum` (strict), `minimum`, `maximum` | `{ "exclusiveMinimum": 0.5, "maximum": 1.0 }` |
| array | `items` (schéma par élément), `minItems`, `maxItems`, `uniqueItems` | `{"items":{"type":"string"},"minItems":3}` |
| object | `properties`, `required`, `additionalProperties` | `"required":["name"]` |
~~~

### Exemples concrets d'outils pour Agentium**

#### Outil 1: Lire un fichier Java

```json
{
  "type": "function",
  "function": {
    "name": "readFile",
    "description": "Lit un fichier Java du projet et renvoie son contenu formaté.",
    "parameters": {
      "type": "object",
      "properties": {
        "path": {
          "type": "string",
          "description": "Chemin relatif du fichier (ex: /Agentium/src/main/agentium/core/client/LlmClient.java)",
          "pattern": "^/[A-Za-z0-9_/.\\-$]+$"
        },
        "maxLines": {
          "type": "integer",
          "description": "Nombre maximal de lignes à lire (optionnel, 0 = tout le fichier)",
          "minimum": 0
        }
      },
      "required": ["path"]
    }
  }
}
```

#### Outil 2: Exécuter une commande shell

```json
{
  "type": "function",
  "function": {
    "name": "executeCommand",
    "description": "Exécute une commande shell dans le répertoire du projet. Nécessite l'approbation de l'utilisateur via shellApproval.",
    "parameters": {
      "type": "object",
      "properties": {
        "command": {
          "type": "string",
          "description": "Commande à exécuter (ex: mvn clean install, git log, tree)",
          "pattern": "^([a-zA-Z0-9_\\./\\-\\+*?]+\\s*)+$"
        }
      },
      "required": ["command"]
    }
  }
}
```

#### Outil 3: Rechercher un fichier dans le workspace

```json
{
  "type": "function",
  "function": {
    "name": "searchFiles",
    "description": "Recherche des fichiers correspondants à un nom ou une extension dans le projet.",
    "parameters": {
      "type": "object",
      "properties": {
        "query": {
          "type": "string",
          "description": "Nom du fichier (ex: '*.java', 'LlmClient*', 'Agentium/agent/**')",
          "pattern": "^\\*?$|^\\.\\..*$|^[A-Za-z0-9_./\\\\-\\+*?]+$"
        }
      },
      "required": ["query"]
    }
  }
}
```

#### Outil 4: Gérer plusieurs paramètres complexes imbriqués

```json
{
  "type": "function",
  "function": {
    "name": "analyzeProjectStructure",
    "description": "Analyse la structure complète d'un projet Java et renvoie un résumé statistique.",
    "parameters": {
      "type": "object",
      "properties": {
        "rootPath": {
          "type": "string",
          "description": "Chemin racine du projet relatif",
          "default": "/Agentium",
          "pattern": "^/"
        },
        "extensions": {
          "type": "array",
          "description": "Liste d'extensions à inclure (ex: [.java, .xml])",
          "items": { "type": "string" },
          "minItems": 1,
          "maxItems": 5
        },
        "includeTests": {
          "type": "boolean",
          "description": "Inclure les fichiers de test ?"
        }
      },
      "required": ["rootPath"]
    }
  }
}
```

### Exemple complet de cycle d'outil**

```json
// ✅ 1. Client envoie: messages + toolSpecifications
[
  { "role": "user", "content": "Quel est le statut de LlmClient.java ?" },
  ...
],
[ { "type": "function", "function": {...} } ]

// 🤔 2. Assistant planifie (choisit quand appeler l'outil):
{
  "role": "assistant",
  "content": "",
  "tool_calls": [
    {
      "id": "call_tool_456",
      "type": "function",
      "function": {
        "name": "readFile",
        "arguments": "{\"path\": \"/Agentium/src/main/agentium/core/client/LlmClient.java\"}"
      }
    }
  ]
}

// 🚀 3. Agentium exécute l'outil et renvoie le résultat:
{
  "role": "tool",
  "content": "// LlmClient.java\npackage agentium.core.client;\n\nimport java.net.URI;\n...",
  "tool_call_id": "call_tool_456"   // ← DOIT correspondre EXACTEMENT à tool_calls[0].id !
}

// 💬 4. Assistant répond avec le résultat:
{
  "role": "assistant",
  "content": "LlmClient.java utilise la classe HttpClient pour..."
}
```

### Langchain4j : Construction d'outils**

```java
List<ToolSpecification> tools = List.of(
    // Outil readFile
    ToolSpecification.builder()
        .name("readFile")
        .description("Lit un fichier Java du projet et renvoie son contenu formaté.")
        .parametersSchema(Json.parse("""
            {
              "type": "object",
              "properties": {
                "path": {
                  "type": "string",
                  "description": "Chemin relatif du fichier"
                },
                "maxLines": {
                  "type": "integer",
                  "minimum": 0,
                  "description": "Nombre max de lignes (0 = tout)"
                }
              },
              "required": ["path"]
            }
            """))
        .build(),
    
    // Outil executeCommand
    ToolSpecification.builder()
        .name("executeCommand")
        .description("Exécute une commande shell dans le répertoire du projet.")
        .parametersSchema(Json.parse("""
            {
              "type": "object",
              "properties": {
                "command": {
                  "type": "string",
                  "description": "Commande à exécuter"
                }
              },
              "required": ["command"]
            }
            """))
        .build()
);

// Injection dans ChatRequest (via langchain4j)
ChatRequest request = ChatRequest.builder()
    .messages(List.of(...))
    .tools(tools)  // ← Liste de ToolSpecification
    .build();
```

### Outils MCP (Model Context Protocol) — Extension dynamique**

Agentium supporte l'ajout **dynamique** d'outils via MCP servers :

```java
// Service MCP fournit des outils en runtime
McpService mcp = new McpService(...);

List<ToolSpecification> allTools = List.of(
    // Outils statiques (définis par le développeur)
    ToolSpecification.builder()...build(),
    
    // + Outils dynamiques MCP (injectés via shellApproval)
    mcp.getToolSpecifications()...
);

// Les outils MCP sont ajoutés à la liste globale et disponibles pour l'AI
ChatRequest request = ChatRequest.builder()
    .messages(messages)
    .tools(allTools)  // ← Mélange statique + MCP
    .build();
```

### Erreurs courantes de construction d'outils**

~~~
| Cause | Message d'erreur | Solution |
|-------|------------------|----------|
| `name` contient des espaces | `"Function name cannot contain spaces"` | Utilisez `_` au lieu d'espace (snake_case) |
| `parametersSchema` invalide | `"Invalid parameters schema: {...}"` | Validez le JSON Schema (ex: via JSONLint) |
| Missing `required` field | `"Missing required field 'path' in tool readFile"` | Ajoutez `"required": ["path"]` |
| Paramètre manquant à l'exécution | `"Parameter 'path' is required but not provided"` | L'AI a oublié de remplir un paramètre obligatoire |
| JSON malformé dans `arguments` | `"Failed to parse arguments: ..."` | Assurez-vous que le JSON est bien encodé (ex: `{"a":"b"}`, pas `{a:b}`) |
~~~


---

## 4️⃣ Headers HTTP complets

### En-têtes standards (obligatoires)

```http
Authorization: Bearer sk-your-api-key-here
Content-Type: application/json
```

### Headers langchain4j ajoute automatiquement

~~~
| Header | Format | Description |
|--------|--------|-------------|
| `Authorization` | Bearer {apiKey} | Clé API fournie par le client |
| `User-Agent` | "langchain4j-java/1.23.0" | Identifiant de la bibliothèque cliente |
~~~

### Headers personnalisés (optionnels)

```java
Map<String, String> custom = Map.of(
    "X-Custom-Header", "ma-valeur",
    "X-API-Version", "v2"
);
// injectés via .customHeaders(custom) dans le builder
```

---

## 5️⃣ Exemples de requêtes complètes

### Cas d'usage 1: Simple chat avec streaming

```java
StreamingChatModel model = OpenAiOfficialResponsesStreamingChatModel.builder()
    .baseUrl("https://api.openai.com/v1")
    .modelName("gpt-4o")
    .apiKey(apiKey)
    .strictTools(true)
    .isMicrosoftFoundry(true)
    .build();

// Requête
ChatRequest request = ChatRequest.builder()
    .messages(List.of(
        SystemMessage.from("Tu es un assistant technique."),
        UserMessage.from("Explique le SRP")
    ))
    .maxTokens(2048)
    .temperature(0.7f)
    .build();

// Streaming (chunk par chunk)
ChatResponse chatResponse = model.chat(request, this::onStreamingChunk);
```

### Cas d'usage 2: Appel de fonction avec tools

```java
List<ToolSpecification> tools = List.of(
    ToolSpecification.builder()
        .name("readFile")
        .description("Lit un fichier Java du projet.")
        .parametersSchema(Json.parse("{\"type\":\"object\",\"properties\":{\"path\":{\"type\":\"string\"}},\"required\":[\"path\"]}}"))
        .build()
);

ChatRequest request = ChatRequest.builder()
    .messages(List.of(
        SystemMessage.from("Aide-moi avec mon code."),
        UserMessage.from("Quel est le SRP ?")
    ))
    .tools(tools)         // <-- outils injectés ici
    .build();
```

### Cas d'usage 3: Conversation système + reasoning effort

```java
var params = OpenAiOfficialResponsesChatRequestParameters.builder()
    .reasoningEffort(ReasoningEffort.HIGH)      // mc.getThink() → "high"/"low"
    .reasoningSummary(Reasoning.Summary.DETAILED)
    .maxOutputTokens(4096)
    .temperature(0.2f)
    .build();

ChatRequest request = ChatRequest.builder()
    .messages(List.of(...))
    .parameters(params)
    .build();
```

---

## 6️⃣ Contraintes et erreurs courantes

### Erreurs HTTP codes

~~~
| Code | Cause probable | Message typique |
|------|----------------|-----------------|
| 401 | Clé API invalide ou absente | "Invalid authorization code" |
| 403 | Rate limit (limite de requêtes) | "Rate limit reached" |
| 429 | Trop d'appels rapides | "Too many requests" |
| 500 | Erreur serveur OpenAI | "Internal server error" |
| 400 | Paramètres invalides | "Invalid message format" / "Missing required field" |
~~~

### Validation côté client (avant envoi)

- `baseUrl` ne doit **jamais** être null ou vide
- `apiKey` doit commencer par `"sk-"` ou contienne une clé valide
- `modelName` est reconnu (ex: `gpt-4o`, `gpt-3.5-turbo`, `o1`)
- `temperature` ∈ [0, 2]
- `maxTokens` > 0 (ou 0 = sans limite)
- `reasoningEffort` ∈ {null, "low", "high"}
- `messages` est une liste non-vide d'au moins un élément

---

## 7️⃣ Références langchain4j

~~~
| Élément | Package | Description |
|---------|---------|-------------|
| Client streaming | `dev.langchain4j.model.openaiofficial.OpenAiOfficialResponsesStreamingChatModel` | Streaming temps réel |
| Paramètres requête | `dev.langchain4j.model.openaiofficial.OpenAiOfficialResponsesChatRequestParameters` | Customisation fine |
| Chat request | `dev.langchain4j.model.chat.request.ChatRequest.Builder` | Construction générique |
| Rôles messages | `SystemMessage`, `UserMessage`, `AssistantMessage` | Encapsulation par rôle |
| Outils | `dev.langchain4j.agent.tool.ToolSpecification` | Définition de fonctions |
~~~

---

## 8️⃣ Mapping OpenAI → langchain4j (règles de conversion)

### Rôles

```
OpenAI       → langchain4j
system       → SystemMessage.from()
user         → UserMessage.from()
assistant    → AssistantMessage.from()
tool_response → ToolResponseMessage.from(name, result)
```

### Outils (appel fonction)

```
OpenAI       → langchain4j
{"type":"function","function":{...}} 
             → ToolSpecification.builder().name("...").description("...")
                                                .parametersSchema(...)
```

### Réponse à un outil

```
OpenAI       → langchain4j
{
  "call_id": "...",      // ← identifiant de l'appel d'outil
  "arguments": "{...}",  // ← arguments JSON (parfois en chaîne!)
  "outputs": [...]       // ← résultats multiples
}
→ ToolResponseMessage.from("call_...", output)
```

---

## 🔁 Flux complet des requêtes d'outils vers l'IA

### Cycle de vie d'une requête d'outil dans Agentium

```mermaid
sequenceDiagram
    participant User as Utilisateur
    participant Agent as Dev/Plan/Jon<br/>(AiAgent)
    participant Memory as ThreadSafeMemory
    participant ToolService as ToolService
    participant LLM as AI Model (o1/gpt-4o)
    participant UI as ChatView
    
    Note over User: 1. Utilisateur pose une question
    User->>Agent: "Quel est le SRP ?"
    
    Agent->>Memory: add(UserMessage("Quel est le SRP ?"))
    
    Loop Chaque tour
        Memory->>ToolService: addMemoryTo(messages)
        ToolService->>LLM: ChatRequest<br/>(messages + tools)
        
        alt LLM choisit un outil
            LLM-->>ToolService: AiMessage avec tool_calls
            ToolService->>ToolService: execute(toolRequest)
            
            alt Outil MCP
                ToolService->>McpService: executeTool()
                McpService-->>ToolService: Résultat
            else Outil built-in (eclipseReadFile, etc.)
                ToolService->>BuiltInTool: run()
                BuiltInTool-->>ToolService: Résultat
            end
            
            ToolService->>Memory: addResult(AiMessage + ToolResponseMessage)
        else LLM répond en texte
            LLM-->>ToolService: AiMessage(text)
            ToolService->>Memory: addResult(AiMessage)
            break
        end
        
    end
    
    Note over UI: 2. Historique complet rendu dans chat
    Memory->>UI: forEach(m -> appendMessage())
```

### Points clés : TOUT est renvoyé à l'IA

#### ✅ Messages utilisateurs
- **Ajoutés** → `ThreadSafeMemory.add(UserMessage, ...)`
- **Sérialisés** → JSON via `ChatMessageSerializer.messageToJson()`
- **Inclus dans le prochain cycle** → `req.getMemory().addMemoryTo(messages)`

#### ✅ Réponses textuelles de l'IA  
- **Ajoutées** → `ThreadSafeMemory.addResult(AiMessage, ...)`
- **Sérialisées** → JSON avec `thinking` et `text` fields
- **Inclus dans le prochain cycle** → réinjectées au LLM

#### ✅ Requiêtes d'outils (tool_calls) ← NOUVEAU
- **Déclenchées** → `AiMessage.toolExecutionRequests()` non-vide
- **Sérialisées** → JSON avec field `tool_execution_requests`:
  ```json
  {
    "role": "assistant",
    "content": null,
    "tool_execution_requests": [
      {
        "id": "call_abc123",
        "name": "eclipseReadFile",
        "arguments": {"filePath": "/Agentium/src/..."}
      }
    ]
  }
  ```
- **Inclus dans le prochain cycle** → la LISTE COMPLÈTE des messages (incluant tool_calls) est passée à `ChatRequest.builder().messages(...)`

#### ✅ Résultats d'outils
- **Exécutés** → `ToolService.execute(toolRequest, ...)`
- **Ajoutés** → `ThreadSafeMemory.addResult(ToolResponseMessage, ...)`
- **Sérialisés** → JSON field `tool_response` avec `content` et `tool_call_id`
- **Inclus dans le prochain cycle** → réinjectées au LLM pour réponse finale

### Exemple complet de flux (JSON)

```java
// Tour 1: Utilisateur demande
Memory.add(UserMessage("Quel est le SRP ?"))

// Tour 2: LLM choisit un outil
ChatRequest messages = [
    SystemMessage("Tu es un assistant Java..."),
    UserMessage("Quel est le SRP ?"),
    AiMessage("Je vais lire AGENTS.md", 
        toolCalls=[{"id":"call_1","name":"eclipseReadFile", 
                   "args":{"path":"/Agentium/AGENTS.md"}}])
]
// Note: L'outil n'a pas encore été exécuté ici

// Tour 3: Agentium exécute l'outil et renvoie le résultat au LLM
ChatRequest messages = [
    SystemMessage("Tu es un assistant Java..."),
    UserMessage("Quel est le SRP ?"),
    AiMessage("Je vais lire AGENTS.md", toolCalls=[...]),  // ← REQUEST
    ToolResponseMessage("call_1", "// contenu du fichier AGENTS.md...")  // ← RESULT
]
// Note: L'IA voit les REQUESTs ET les RESULTS dans le même message

// Tour 4: LLM répond avec la réponse finale
ChatRequest messages = [
    SystemMessage("Tu es un assistant Java..."),
    UserMessage("Quel est le SRP ?"),
    AiMessage("Je vais lire AGENTS.md", toolCalls=[...]),  // ← REQUEST (tour 2)
    ToolResponseMessage("call_1", "// contenu du fichier..."),  // ← RESULT (tour 3)
    AiMessage("Le SRP est : Single Responsibility Principle...")  // ← FINAL ANSWER
]
```

### Implémentation critique

#### Sérialisation complète (ChatMessageSerializer)

```java
// Dans FileAgentHistoryStore.toJsonl()
ChatMessageSerializer.messageToJson(aiMessageWithToolCalls)
// → Retourne ENTIER le message JSON avec tool_execution_requests field

// Exemple de sortie :
{
  "role": "assistant",
  "content": null,
  "tool_execution_requests": [
    {
      "id": "call_eclipse_456",
      "name": "eclipseReadFile",
      "arguments": {"filePath": "/Agentium/AGENTS.md"}
    }
  ]
}
```

#### Réinjection dans le cycle suivant (ToolService.executeLoop)

```java
// Ligne 172-173 ToolService.java
var messages = new ArrayList<>(toOneSystemMessage(req.staticMessages));
req.getMemory().addMemoryTo(messages); // ← TODOE mémoire COMPLETE incluse

// Ligne 184-185
response = req.call(builder.build());

// Le prochain cycle reprenra les messages actuels + nouveaux résultats
```

#### Mémoire comme source de vérité unique

```java
// ThreadSafeMemory.java — addMemoryTo()
public synchronized void addMemoryTo(Collection<ChatMessage> list) {
    list.addAll(memory);  // ← Ajoute TOUS les messages stockés :
                          //   - UserMessages (utilisateurs)
                          //   - AiMessages avec tool_calls (requêtes d'outils)
                          //   - ToolResponseMessages (résultats d'outils)
                          //   - Autres assistant text responses
}
```

### Pourquoi c'est important

1. **Pas de perte d'information** : L'IA voit TOUS les appels d'outils précédents, pas seulement les résultats
2. **Contexte complet pour le reasoning** : L'IA peut analyser ses propres requêtes d'outils (ex: détecter une boucle infinie)
3. **Débogage facilité** : On voit dans l'historique complet ce que l'IA a demandé vs ce qu'elle a reçu
4. **Support des outils récurrents** : Si l'IA demande un outil multiple fois, toutes les instances sont gardées

### Erreurs à éviter ❌

```java
// ❌ Mauvais: Ajouter seulement le résultat sans la request
memory.add(ToolResponseMessage.from(...))  // → L'IA perd le contexte de SA requête

// ✅ Bon: Le framework fait ça automatiquement via addResult()
memory.addResult(response)  // → Ajoute AiMessage + ToolResponseMessages ensemble
```
