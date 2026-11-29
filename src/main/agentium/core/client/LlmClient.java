package agentium.core.client;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
	import agentium.core.config.Settings;

/**
 * Client HTTP vers un endpoint OpenAI-compatible (llama.cpp local). Utilise uniquement
 * l'API JDK `java.net.http` : aucune dépendance externe, donc compilable hors OSGi.
 */
public class LlmClient {

	private final Settings settings;
	private final HttpClient httpClient;

	public LlmClient(Settings settings) {
		this.settings = settings;
		this.httpClient = HttpClient.newBuilder()
			.connectTimeout(Duration.ofMillis(settings.getConnectTimeoutMs()))
			.build();
	}

	/** Parse une réponse JSON brute en `Map<String,Object>` (facade publique du parser interne). */
	public static Map<String, Object> parse(String body) {
		Object parsed = JsonParser.parse(body);
		if (!(parsed instanceof Map<?, ?> map)) throw new IllegalStateException("Réponse JSON invalide : " + body);
		Map<String, Object> result = new LinkedHashMap<>();
		for (Map.Entry<?, ?> e : map.entrySet()) {
			result.put(String.valueOf(e.getKey()), e.getValue());
		}
		return result;
	}

	/** Liste des modèles exposés par l'endpoint (`GET /v1/models`). */
	public List<String> listModels() throws IOException, InterruptedException {
		String url = settings.getEndpoint().replaceAll("/+$", "") + "/v1/models";
		HttpRequest request = HttpRequest.newBuilder(URI.create(url))
			.header("Authorization", "Bearer " + settings.getApiKey())
			.timeout(Duration.ofMillis(settings.getReadTimeoutMs()))
			.GET()
			.build();

		String body = null;
		for (int attempt = 0; attempt <= settings.getMaxRetries(); attempt++) {
			try {
				body = httpClient.send(request, HttpResponse.BodyHandlers.ofString()).body();
				break;
			} catch (IOException e) {
				if (attempt == settings.getMaxRetries()) throw new RuntimeException("Échec GET /v1/models après retries : " + e.getMessage(), e);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				throw new RuntimeException("GET /v1/models interrompu", e);
			}
		}
		if (body == null || body.isBlank()) throw new RuntimeException("Réponse /v1/models vide");

		Map<String, Object> parsed = parseJson(body);
		List<?> data = (List<?>) parsed.get("data");
		return data.stream().map(entry -> ((Map<?, ?>) entry).get("id")).map(String::valueOf).toList();
	}

	/** Envoi d'une requête de chat non-streaming ; renvoie le contenu du choix principal. */
	public String chat(ChatCompletionRequest request) throws IOException, InterruptedException {
		String url = settings.getEndpoint().replaceAll("/+$", "") + "/v1/chat/completions";
		HttpRequest.BodyPublisher publisher = bodyPublisher(request);

		HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
			.header("Authorization", "Bearer " + settings.getApiKey())
			.timeout(Duration.ofMillis(settings.getReadTimeoutMs()));
		if (request.isStream()) {
			builder.header("stream", "true");
		} else {
			builder.header("Content-Type", "application/json");
		}

		String content = "";
		for (int attempt = 0; attempt <= settings.getMaxRetries(); attempt++) {
			try {
				HttpRequest req = builder.POST(publisher).build();
				HttpResponse<String> response = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
				if (response.statusCode() == 200) {
					Map<?, ?> bodyMap = parseJson(response.body());
					List<?> choices = (List<?>) bodyMap.get("choices");
					Object firstChoice = choices.isEmpty() ? null : choices.get(0);
					Object messageObj = ((Map<?, ?>) firstChoice).get("message");
					content = messageObj == null ? "" : String.valueOf(((Map<?, ?>) messageObj).get("content"));
				} else {
					throw new IOException("HTTP " + response.statusCode() + ": " + response.body());
				}
				return content;
			} catch (IOException e) {
				if (attempt == settings.getMaxRetries()) {
					throw new RuntimeException("Échec du chat après retries : " + e.getMessage(), e);
				}
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				throw new RuntimeException("Chat interrompu", e);
			}
		}
		return content;
	}

	/** Rendu incrémental : émet un événement par delta de token reçu (SSE). */
	public java.util.stream.Stream<StreamingEvent> stream(ChatCompletionRequest request) {
		String url = settings.getEndpoint().replaceAll("/+$", "") + "/v1/chat/completions";
		HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
			.header("Authorization", "Bearer " + settings.getApiKey())
			.timeout(Duration.ofMillis(settings.getReadTimeoutMs()))
			.header("stream", "true");

		try {
			return httpClient.sendAsync(builder.POST(bodyPublisher(request)).build(),
					HttpResponse.BodyHandlers.ofString()).join().body().lines()
				.filter(line -> line.startsWith("data:"))
				.map(line -> line.substring(5).trim())
				.filter(data -> !data.isEmpty() && !"[DONE]".equals(data))
				.map(this::parseSseEvent);
		} catch (RuntimeException e) {
			throw new RuntimeException("Échec du streaming : " + e.getMessage(), e);
		}
	}

	private HttpRequest.BodyPublisher bodyPublisher(ChatCompletionRequest request) {
		String json = Map.of(
			"model", request.getModel(),
			"messages", request.getMessages(),
			"stream", request.isStream(),
			"temperature", request.getTemperature() != null ? request.getTemperature() : 0.7
		).toString();
		return HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8);
	}

	private Map<String, Object> parseJson(String body) {
		Object parsed = JsonParser.parse(body);
		if (parsed instanceof Map<?, ?> map) {
			Map<String, Object> result = new LinkedHashMap<>();
			for (Map.Entry<?, ?> e : map.entrySet()) {
				result.put(String.valueOf(e.getKey()), e.getValue());
			}
			return result;
		}
		throw new IllegalStateException("Réponse JSON invalide : " + body);
	}

	private StreamingEvent parseSseEvent(String data) {
		Map<String, Object> event = new LinkedHashMap<>();
		if (data.startsWith("event:")) {
			event.put("type", String.valueOf(data.substring(6).trim()));
		}
		if (data.startsWith("data:")) {
			Object parsed = JsonParser.parse(data.substring(5).trim());
			if (parsed instanceof Map<?, ?> map) {
				for (Map.Entry<?, ?> e : map.entrySet()) {
					event.put(String.valueOf(e.getKey()), e.getValue());
				}
			}
		}
		return StreamingEvent.from(event);
	}

	/** Événement SSE : un delta de token reçu pendant le streaming. */
	public static class StreamingEvent {
		private final String type;
		private final Map<String, Object> data;

		private StreamingEvent(String type, Map<String, Object> data) {
			this.type = type;
			this.data = data;
		}

		public static StreamingEvent from(Map<String, Object> event) {
			return new StreamingEvent(event.get("type") != null ? String.valueOf(event.get("type")) : "message",
				event.isEmpty() ? Map.of() : event);
		}

		public String getType() { return type; }

		public Map<String, Object> getData() { return data; }

		/** Contenu d'un delta de message (`choices[0].delta.content`). */
		public String contentDelta() {
			Object choice = data.get("choices");
			if (choice instanceof List<?> list && !list.isEmpty()) {
				Map<?, ?> firstChoiceMap = (Map<?, ?>) list.get(0);
				Map<?, ?> deltaMap = ((Map<?, ?>) firstChoiceMap.get("delta"));
				return deltaMap != null ? String.valueOf(deltaMap.get("content")) : "";
			}
			return "";
		}

		public boolean isDone() { return "done".equals(type); }
	}

	/** Parser JSON minimal sans dépendance (Jackson/Gson non disponibles hors OSGi). */
	static final class JsonParser {

		private static Object parse(String text) {
			int[] pos = new int[] { skipWs(text, 0) };
			if (pos[0] >= text.length()) return null;
			char c = text.charAt(pos[0]++);
			switch (c) {
				case '{': return parseObject(text, pos);
				case '[': return parseArray(text, pos);
				case '"': return parseString(text, pos);
				default: throw new IllegalStateException("Token invalide : " + c);
			}
		}

		private static Object parseObject(String text, int[] pos) {
			Map<String, Object> map = new LinkedHashMap<>();
			pos[0] = skipWs(text, pos[0]);
			if (text.charAt(pos[0]) == '}') return map;
			while (pos[0] < text.length()) {
				Object parsedKey = parseString(text, pos);
				if (!(parsedKey instanceof String)) throw new IllegalStateException("Clé JSON non-string");
				String rawKey = (String) parsedKey;
				if (!(rawKey instanceof String)) throw new IllegalStateException("Clé JSON non-string");
				map.put((String) rawKey, parseValue(text, text.charAt(pos[0]++), pos));
				pos[0] = skipWs(text, pos[0]);
				if (pos[0] < text.length() && text.charAt(pos[0]) == ',') { pos[0]++; continue; }
				break;
			}
			return map;
		}

		private static Object parseArray(String text, int[] pos) {
			List<Object> list = new ArrayList<>();
			pos[0] = skipWs(text, pos[0]);
			if (text.charAt(pos[0]) == ']') return list;
			while (pos[0] < text.length()) {
				list.add(parseValue(text, text.charAt(pos[0]++), pos));
				pos[0] = skipWs(text, pos[0]);
				if (pos[0] < text.length() && text.charAt(pos[0]) == ',') { pos[0]++; continue; }
				break;
			}
			return list;
		}

		private static Object parseString(String text, int[] pos) {
			StringBuilder sb = new StringBuilder();
			while (pos[0] < text.length()) {
				char c = text.charAt(pos[0]++);
				if (c == '\\' && pos[0] < text.length()) {
					char e = text.charAt(pos[0]++);
					sb.append(e == 'n' ? '\n' : e);
				} else if (c == '"') {
					return sb.toString();
				} else {
					sb.append(c);
				}
			}
			throw new IllegalStateException("String non terminé");
		}

		private static Object parseValue(String text, char c, int[] pos) {
			switch (c) {
				case '{': return parseObject(text, pos);
				case '[': return parseArray(text, pos);
				case '"': return parseString(text, pos);
				default:
					if (c == 't') { skipLiteral(text, "true", pos); return Boolean.TRUE; }
					if (c == 'f') { skipLiteral(text, "false", pos); return Boolean.FALSE; }
					if (c == 'n') { pos[0] += 4; return null; }
					return parseNumber(text, pos[0]);
			}
		}

		private static Object parseNumber(String text, int start) {
			int end = start;
			while (end < text.length()) {
				char c = text.charAt(end);
				if (!Character.isLetterOrDigit(c) && c != '-' && c != '+' && c != '.') break;
				end++;
			}
			return Double.parseDouble(text.substring(start, end));
		}

		private static void skipLiteral(String text, String lit, int[] pos) {
			int len = lit.length();
			if (text.regionMatches(pos[0], lit, 0, len)) {
				pos[0] += len;
			} else {
				throw new IllegalStateException("Littéral invalide : " + lit);
			}
		}

		private static int skipWs(String text, int i) {
			while (i < text.length() && Character.isWhitespace(text.charAt(i))) i++;
			return i;
		}
	}

}
