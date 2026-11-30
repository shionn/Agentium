package agentium.core.client;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import agentium.core.config.Settings;

/**
 * Client HTTP vers un endpoint OpenAI-compatible (llama.cpp local). Utilise l'API JDK `java.net.http` ;
 * la sérialisation JSON repose sur Gson (`com.google.gson`, bundle OSGi), pour écrire et lire.
 */
public class LlmClient {

	private final Settings settings;
	private volatile HttpClient httpClient;
	private final Gson gson = new Gson();

	public LlmClient(Settings settings) {
		this.settings = settings;
	}

	/** Rebuild le client à la demande : les timeouts sont lus dans le store actuel (évite un timeout figé au premier appel). */
	private HttpClient httpClient() {
		int connectTimeoutMs = Math.max(1, settings.getConnectTimeoutMs()); // HttpClient rejette une durée <= 0 (PT0S)
		return httpClient != null ? httpClient : (httpClient = HttpClient.newBuilder()
			.connectTimeout(Duration.ofMillis(connectTimeoutMs))
			.build());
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
				body = httpClient().send(request, HttpResponse.BodyHandlers.ofString()).body();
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
				HttpResponse<String> response = httpClient().send(req, HttpResponse.BodyHandlers.ofString());
				if (response.statusCode() == 200) {
					Map<?, ?> bodyMap = gson.fromJson(response.body(), Map.class);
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
			return httpClient().sendAsync(builder.POST(bodyPublisher(request)).build(),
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
		Map<String, Object> payload = Map.of(
			"model", request.getModel(),
			"messages", request.getMessages(),
			"stream", request.isStream(),
			"temperature", request.getTemperature() != null ? request.getTemperature() : 0.7
		);
		return HttpRequest.BodyPublishers.ofString(gson.toJson(payload), StandardCharsets.UTF_8);
	}

	private Map<String, Object> parseJson(String body) {
		return gson.fromJson(body, new TypeToken<Map<String, Object>>() {}.getType());
	}


	private StreamingEvent parseSseEvent(String data) {
		Map<String, Object> event = new java.util.LinkedHashMap<>();
		if (data.startsWith("event:")) {
			event.put("type", String.valueOf(data.substring(6).trim()));
		}
		if (data.startsWith("data:")) {
			try {
				Map<String, Object> parsed = parseJson(data.substring(5).trim());
				event.putAll(parsed);
			} catch (RuntimeException e) {
				throw new IllegalStateException("Événement SSE invalide : " + data, e);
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

}
