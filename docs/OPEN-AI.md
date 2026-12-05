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

# Spécification OpenAI API (langchain4j v1.23.0)

## Architecture technique

~~~
| Élément | Description |
|---------|-------------|
| **Library** | `dev.langchain4j.model.openaiofficial` (v1.23.0+) |
| **Type de client** | `OpenAiOfficialResponsesStreamingChatModel` pour le streaming |
| **Builder** | `.builder()` pattern immuable |
| **Pattern d'exécution** | Stateless singleton, configuration par LlmConfig |
~~~

---

## 1️⃣ Configuration du modèle (niveau builder)

### Paramètres invariants (définis une fois au build)

```java
OpenAiOfficialResponsesStreamingChatModel.builder()
    .baseUrl(baseUrlFor(c))                // https://api.openai.com/v1
    .modelName(c.getModel())               // "gpt-4o", "o1", "o3-mini"
    .apiKey(c.getApiKey())                 // Bearer token
    .strictTools(true)                     // Activation des outils stricts
    .isMicrosoftFoundry(true)              // Support Microsoft Foundry
    .timeout(c.getTimeout())               // java.time.Duration
    .customHeaders(c.getHeaderParams())   // Map<String, String> additionnel
```

### Paramètres par défaut de requête (optionnels)

```java
OpenAiOfficialResponsesChatRequestParameters.builder()
    .maxOutputTokens(c.getMaxTokens())     // 0 = aucun token, null = aucune limite
```

---

## 2️⃣ Structure `messages` — Détails complets

### Format attendu (JSON)

```json
{
  "role": "string",
  "content": "string|array"
}
```

### Champ `role` — Domaines de valeurs (exhaustif)**

~~~
| Valeur | Description | langchain4j Class | Position typique |
|--------|-------------|-------------------|------------------|
| `system` | Instructions système, contexte global | `SystemMessage.from(...)` | **En premier**, avant tout dialogue |
| `user` | Message utilisateur final (texte, images, fichiers) | `UserMessage.from(...)` | Après system/assistant/tool_response |
| `assistant` | Réponse de l'assistant (texte ou appel d'outil) | `AssistantMessage.from(...)` | Après user/system |
| `tool` | Résultat retourné par un outil exécuté | `ToolResponseMessage.from(name, result)` | **Après** assistant/tool_call |
~~~

### Champ `content` — Types de contenu

```java
// Type 1: Texte simple (le plus courant)
String text = "Bonjour";

// Type 2: Array mixte (recommandé pour multi-modalité GPT-4V/o3)
List<Object> mixed = Arrays.asList(
    TextContentPart.from("Quel est le prix ?"),
    ImageContentPart.from(base64Image),        // optionnel, images (PNG/JPG)
    DocumentContentPart.from(fileUrl, MediaType.IMAGE)  // optionnel, fichiers PDF/TXT
);
```

### Construction du UserMessage (Modèle llmpeon)
Lorsqu'un utilisateur envoie un message avec des fichiers ou que le système injecte du contexte, la requête ne contient pas de pièces jointes séparées au niveau HTTP. Le Core assemble **une seule** `UserMessage` dont le contenu est une liste d'objets agrégés dans cet ordre précis :

1.  **Context Inputs** : Contenu des éléments sélectionnés (ex: AGENTS.md) rendus via `.toContents()`.
2.  **Input Text** : Le texte brut saisi par l'utilisateur.
3.  **Attachments** : Contenu des fichiers joints, également extraits via `.toContents()` et ajoutés à la suite du texte.

Cette approche garantit que toutes les informations nécessaires sont présentes dans le bloc `user` de la requête HTTP, sans dépendre du support "multipart" ou "files" spécifique du fournisseur d'API (plus robuste pour le passage entre différents modèles).

### Appel d'outil (`tool_calls`) — Champ assistant spécial

Quand un assistant **appelle** un outil (avant exécution), le message contient :

```json
{
  "role": "assistant",
  "content": "Pour répondre, je vais utiliser l'outil readFile...",
  "tool_calls": [
    {
      "id": "call_abc123",              // ← identifiant unique généré par OpenAI
      "type": "function",
      "function": {
        "name": "readFile",             // ← nom de l'outil connu
        "arguments": "{\"path\": \"src/main/agentium/core/client/LlmClient.java\"}"  // ← JSON stringifié !
      }
    }
  ]
}
```

### Exemple complet de conversation (chat + outils)

```json
[
  {
    "role": "system",
    "content": "Tu es un assistant technique expert en Java/Eclipse. Utilise readFile pour explorer le code."
  },
  {
    "role": "user",
    "content": "Quel est le champ 'role' dans les messages OpenAI ?"
  },
  // Assistant appelle l'outil (tool_calls)
  {
    "role": "assistant",
    "content": "",
    "tool_calls": [
      {
        "id": "call_x7z9y",
        "type": "function",
        "function": {
          "name": "readFile",
          "arguments": "{\"path\": \"OPEN-AI.md\", \"project\": \"Agentium\"}"
        }
      }
    ]
  },
  // Résultat de l'outil (tool_response) → envoyé par le client après exécution
  {
    "role": "tool",
    "content": "[...contenu du fichier...]",
    "tool_call_id": "call_x7z9y"       // ← DOIT correspondre au id du tool_call !
  },
  {
    "role": "assistant",
    "content": "Les rôles valides sont : system, user, assistant, tool."
  }
]
```

### Exemple simple (chat texte uniquement)

```json
[
  {
    "role": "system",
    "content": "Tu es un assistant technique expert en Java/Eclipse."
  },
  {
    "role": "user",
    "content": "Explique-moi l'indentation en Java"
  },
  {
    "role": "assistant",
    "content": "En Java, on utilise des tabulations (ou 4 espaces)..."
  }
]
```

### Langchain4j : Mapping Rôles → Classes

| OpenAI Role | langchain4j Builder | Exemple de construction |
|-------------|---------------------|-------------------------|
| `system` | `ChatRequest.builder().addMessages(SystemMessage.from(...))` | `SystemMessage.from("Tu es un expert...")` |
| `user` | `.addMessages(UserMessage.from(...))` | `UserMessage.from("Bonjour")` ou `UserMessage.from(text, images...)` |
| `assistant` | `.addMessages(AssistantMessage.from(...))` | `AssistantMessage.from("Réponse...")` |
| `tool` | `.addMessages(ToolResponseMessage.from(id, result))` | `ToolResponseMessage.from("call_x7z9y", "contenu")` |

---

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
