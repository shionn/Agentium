package agentium.core.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.eclipse.e4.core.di.annotations.Creatable;

import com.google.gson.Gson;

import agentium.core.config.Settings;
import jakarta.inject.Inject;

/**
 * Client HTTP vers un endpoint OpenAI-compatible (llama.cpp local). Transport : {@link HttpURLConnection} ;
 * la sérialisation JSON repose sur Gson (`com.google.gson`, bundle OSGi), pour écrire et lire.
 * La génération de l'IA est lue en streaming serveur-événement (SSE) : chaque delta arrive à la demande,
 * ce qui permet un rendu token-par-token dans l'UI et une interruption propre via {@link #stopCurrentRequest()}.
 */
@Creatable
public class LlmClient {

	private final Settings settings;
	private final Gson gson = new Gson();
	/** Connexion HTTP en cours de génération ; utilisée par stopCurrentRequest() pour la couper depuis un autre thread. */
	private volatile HttpURLConnection currentConnection;

	@Inject
	public LlmClient(Settings settings) {
		this.settings = settings;
	}

	/** Liste des modèles exposés par l'endpoint (`GET /v1/models`). */
	public List<String> listModels() throws IOException, InterruptedException {
		String url = settings.getEndpoint().replaceAll("/+$", "") + "/v1/models";
		HttpURLConnection conn = openConnection(url);
		conn.setRequestMethod("GET");
		try {
			int code = conn.getResponseCode();
			if (code != 200) throw new IOException("HTTP " + code + ": " + readErrorBody(conn));
			String body = readAll(conn.getInputStream());
			Map<String, Object> parsed = parseJson(body);
			List<?> data = (List<?>) parsed.get("data");
			return data.stream().map(entry -> ((Map<?, ?>) entry).get("id")).map(String::valueOf).toList();
		} finally {
			conn.disconnect();
		}
	}

	/** Rendu incrémental : émet chaque chunk reçu (SSE) au caller via onEvent, jusqu'à `[DONE]` ou interruption. */
	public void stream(ChatCompletionRequest request, Consumer<StreamingEvent> onEvent) throws IOException, InterruptedException {
		String url = settings.getEndpoint().replaceAll("/+$", "") + "/v1/chat/completions";
		HttpURLConnection conn = openConnection(url);
		conn.setRequestMethod("POST");
		conn.setDoOutput(true);
		conn.setRequestProperty("Authorization", "Bearer " + settings.getApiKey());
		conn.setRequestProperty("stream", "true");

		try {
			byte[] bodyBytes = gson.toJson(Map.of(
				"model", request.getModel(),
				"messages", request.getMessages(),
				"temperature", request.getTemperature() != null ? request.getTemperature() : 0.7,
				"stream", true // SSE requis au corps de la requête (header HTTP non lu par le serveur) ; sinon réponse unique JSON, pas de chunks
			)).getBytes(StandardCharsets.UTF_8);
			streamingBody(conn, bodyBytes);

			int code = conn.getResponseCode();
			if (code != 200) throw new IOException("HTTP " + code + ": " + readErrorBody(conn));

			// Connexion en cours : stopCurrentRequest() peut la couper ici (avant même la lecture).
			currentConnection = conn;
			BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
			try {
				String line;
				while ((line = reader.readLine()) != null) { // blocable jusqu'au prochain chunk ; interrompu par disconnect()
					if (!line.startsWith("data:")) continue;
					String data = line.substring(5).trim();
					if (data.isEmpty() || "[DONE]".equals(data)) break; // fin du stream
					onEvent.accept(parseSseEvent(data)); // émission live : l'UI reçoit chaque token dès réception, sans tampon
				}
			} finally {
				currentConnection = null;
			}
		} finally {
			conn.disconnect();
		}
	}

	/** Annule la requête HTTP en cours de génération depuis n'importe quel thread (ex: bouton Stop). */
	public void stopCurrentRequest() {
		HttpURLConnection conn = currentConnection;
		if (conn != null) try { conn.disconnect(); } catch (Exception ignore) {}
	}

	private HttpURLConnection openConnection(String url) throws IOException {
		int connectTimeoutMs = Math.max(1, settings.getConnectTimeoutMs()); // rejette une durée <= 0 (PT0S)
		URL u = new URL(url);
		HttpURLConnection conn = (HttpURLConnection) u.openConnection();
		conn.setConnectTimeout(connectTimeoutMs);
		conn.setReadTimeout(Math.max(1, settings.getReadTimeoutMs()));
		return conn;
	}

	private void streamingBody(HttpURLConnection conn, byte[] bodyBytes) throws IOException {
		try (OutputStream os = conn.getOutputStream()) {
			os.write(bodyBytes);
			os.flush();
		}
	}

	private String readErrorBody(HttpURLConnection conn) throws IOException {
		return readAll(conn.getErrorStream());
	}

	private String readAll(InputStream in) throws IOException {
		if (in == null) return "";
		StringBuilder sb = new StringBuilder();
		byte[] buf = new byte[4096];
		int n;
		while ((n = in.read(buf)) != -1) sb.append(new String(buf, 0, n, StandardCharsets.UTF_8));
		return sb.toString();
	}

	private Map<String, Object> parseJson(String body) {
		return gson.fromJson(body, new com.google.gson.reflect.TypeToken<Map<String, Object>>() {}.getType());
	}

	// TODO à Extraire ?
	private StreamingEvent parseSseEvent(String data) {
		Map<String, Object> event = new java.util.LinkedHashMap<>();
		if (data.startsWith("event:")) {
			event.put("type", String.valueOf(data.substring(6).trim()));
		}
		if (!data.isEmpty() && !"[DONE]".equals(data)) { // data est déjà le JSON pur (préfixe "data:" retiré par stream(), L81-82) ; on ne recoupe plus ici pour ne pas tronquer le corps
			try {
				Map<String, Object> parsed = parseJson(data.trim()); // data est déjà le JSON pur (préfixe "data:" retiré par stream(), L81-82) ; aucun substring ici
				event.putAll(parsed);
			} catch (RuntimeException e) {
				throw new IllegalStateException("Événement SSE invalide : " + data, e);
			}
		}
		return StreamingEvent.from(event);
	}

	// TODO extraire ?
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

		/** Texte affiché d'un delta : concatène le reasoning (`reasoning_content`) et la réponse (`content`). Ormith émet du texte uniquement dans `reasoning_content`, jamais dans `content`. */
		public String contentDelta() {
			Object choice = data.get("choices");
			if (choice instanceof List<?> list && !list.isEmpty()) {
				Map<?, ?> firstChoiceMap = (Map<?, ?>) list.get(0);
				Map<?, ?> deltaMap = ((Map<?, ?>) firstChoiceMap.get("delta"));
				StringBuilder sb = new StringBuilder();
				Object reasoning = deltaMap != null ? deltaMap.get("reasoning_content") : null;
				if (reasoning != null) sb.append(reasoning);
				// La phase réponse arrive dans des chunks sans reasoning_content (reasoning déjà affiché par les chunks précédents) ; on lit donc `content` ici et on le concatène directement au texte accumulé.
				Object content = deltaMap != null ? deltaMap.get("content") : null; // chunk de la phase réponse (reasoning_content absent) ; concaténation directe avec le reasoning déjà affiché dans les chunks précédents
				if (content != null) sb.append(content);
				return sb.toString();
			}
			return "";
		}

		public boolean isDone() { return "done".equals(type); }
	}

}
