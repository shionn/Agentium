# Protocole OpenAI Streaming API (SSE)

## Vue d'ensemble

L'API OpenAI utilise **Server-Sent Events (SSE)** pour le streaming en temps réel. Ce guide résume la structure des réponses, la détection de fin et le flux complet.

---

## 1. Structure d'un chunk de réponse

Chaque événement SSE reçu du serveur OpenAI a la forme :

```
data: {"id":"resp-xxx","choices":[{"delta":{"content":"a"},"finish_reason":null}]}

data: {"id":"resp-xxx","choices":[{"delta":{"content":"b"},"finish_reason":null}]}

data: {"id":"resp-xxx","choices":[{"delta":{"content":"c"},"finish_reason":null}]}
```

### Format SSE standard
- Chaque ligne commence par `data: ` suivi du JSON brut
- Les lignes sont séparées par `\n\n`
- Le JSON contient :
  - `id` — identifiant unique de la réponse
  - `choices` — tableau contenant un objet avec :
    - `delta` — le texte généré dans ce chunk (ou `reasoning_content` pour les modèles avec raisonnement)
    - `finish_reason` — `null` tant que la génération continue, ou `"stop"`/`"length"` à la fin

---

## 2. Détection de fin de réponse

**Marqueur de fin** : `[DONE]`

Quand OpenAI termine la génération, il envoie un événement spécial **sans JSON**, juste le texte brut :

```
data: [DONE]
```

Ce message signale :
- La fin de la réponse complète
- Le moment où le client doit fermer la connexion SSE

### Implémentation dans `SseEventParser.java`

Le cas `[DONE]` est déjà géré dans [`SseEventParser.parse()`](/Agentium/src/main/agentium/core/client/SseEventParser.java):

```java
if (!data.isEmpty() && !"[DONE]".equals(data)) {
    try {
        Map<String, Object> parsed = parseJson(data.trim());
        event.putAll(parsed);
    } catch (RuntimeException e) {
        throw new IllegalStateException("Événement SSE invalide : " + data, e);
    }
}
```

---

## 3. Flux de réponse complète

**Non, pas tout d'un coup.** Le fonctionnement est :

1. **Streaming continu** — OpenAI envoie les chunks en temps réel, dès qu'il génère du texte
2. **Pas de réponse finale unique** — il n'y a pas un message "réponse complète" après tous les chunks
3. **Le client assemble** — c'est le client qui doit concaténer tous les `delta.content` pour obtenir la réponse complète

```
Client reçoit : "a" → affiche "a"
                "b" → affiche "ab"
                "c" → affiche "abc"
                ...
                [DONE] → stop, réponse = "abc..."
```

---

## 4. Cas particuliers (Ormith / modèles avec raisonnement)

Pour les modèles comme Ormith qui séparent **raisonnement** et **réponse** :

- Les premiers chunks contiennent `reasoning_content` (raisonnement)
- Les derniers chunks ne contiennent que `content` (réponse finale)
- Le `delta.content` peut être absent dans certains chunks, ou `reasoning_content` dans d'autres

### Exemple de flux Ormith

```
data: {"choices":[{"delta":{"reasoning_content":"Le problème demande de..."},"content":null}]}
data: {"choices":[{"delta":{"reasoning_content":"donc la réponse est..."},"content":null}]}
data: {"choices":[{"delta":{"reasoning_content":"","content":"réponse finale"},"finish_reason":"stop"}]}
```

### Implémentation dans `StreamingEvent.contentDelta()`

La méthode [`StreamingEvent.contentDelta()`](/Agentium/src/main/agentium/core/client/StreamingEvent.java) gère ce cas :

```java
public String contentDelta() {
    Object choice = data.get("choices");
    if (choice instanceof List<?> list && !list.isEmpty()) {
        Map<?, ?> firstChoiceMap = (Map<?, ?>) list.get(0);
        Map<?, ?> deltaMap = ((Map<?, ?>) firstChoiceMap.get("delta"));
        StringBuilder sb = new StringBuilder();
        
        Object reasoning = deltaMap != null ? deltaMap.get("reasoning_content") : null;
        if (reasoning != null) sb.append(reasoning);
        
        Object content = deltaMap != null ? deltaMap.get("content") : null;
        if (content != null) sb.append(content);
        
        return sb.toString();
    }
    return "";
}
```

---

## 5. Résumé technique

| Élément | Description |
|---------|-------------|
| **Format** | Server-Sent Events (SSE), `text/event-stream` |
| **Chunk structure** | JSON avec `choices[0].delta.{content/reasoning_content}` |
| **Fin de réponse** | Événement `data: [DONE]` (texte brut, pas JSON) |
| **Réponse complète** | Flux continu d'événements SSE, assemblé par le client |
| **Détection fin** | Vérifier `"[DONE]".equals(data)` avant parse JSON |

---

## 6. Exemple de code client (Java)

```java
HttpClient httpClient = ...;
String url = "https://api.openai.com/v1/chat/completions";

// Envoi de la requête avec streaming
HttpRequest request = HttpRequest.newBuilder()
    .uri(URI.create(url))
    .header("Authorization", "Bearer " + apiKey)
    .header("Content-Type", "application/json")
    .POST(HttpRequest.BodyPublishers.ofString("""
        {
            "model": "gpt-4o",
            "messages": [{"role": "user", "content": "Bonjour"}],
            "stream": true
        }
        """))
    .build();

// Lecture du flux SSE
try (InputStream response = httpClient.send(request, HttpResponse.BodyHandlers.ofLine()).body()) {
    String line;
    StringBuilder fullResponse = new StringBuilder();
    
    while ((line = reader.readLine()) != null) {
        if (line.startsWith("data: ")) {
            String data = line.substring(6).trim();
            
            if ("[DONE]".equals(data)) {
                break; // Fin du streaming
            }
            
            if (!data.isEmpty()) {
                StreamingEvent event = parser.parse(data);
                fullResponse.append(event.contentDelta());
            }
        }
    }
    
    return fullResponse.toString();
}
```

---

## Références

- [OpenAI API Reference - Streaming Events](https://platform.openai.com/docs/api-reference/chat/streaming)
- [Server-Sent Events Specification](https://html.spec.whatwg.org/multipage/server-sent-events.html)
- [Guide OpenAI SSE Streaming (David Richards)](https://davidrichards.tech/blog/openai-sse-streaming-api)
