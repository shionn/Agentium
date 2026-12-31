package agentium.core.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.eclipse.e4.core.di.annotations.Creatable;

import com.google.gson.Gson;

import agentium.core.config.Settings;
import agentium.core.model.request.Request;
import agentium.core.model.response.Response;
import agentium.core.model.response.builder.ResponseBuilder;
import agentium.core.model.response.sse.Sse;
import agentium.core.model.response.sse.SseReader;
import jakarta.inject.Inject;

/**
 * Client HTTP vers un endpoint OpenAI-compatible (llama.cpp local). Transport : {@link HttpURLConnection} ;
 * la sérialisation JSON repose sur Gson (`com.google.gson`, bundle OSGi), pour écrire et lire.
 * La génération de l'IA est lue en streaming serveur-événement (SSE) : chaque delta arrive à la demande,
 * ce qui permet un rendu token-par-token dans l'UI et une interruption propre via {@link #stopCurrentRequest()}.
 */
@Creatable
public class LlmClient {

	private final  HttpUrlConnectionBuilder connectionBuilder;
	private final Settings settings;
	private final Gson gson = new Gson();
	/** Connexion HTTP en cours de génération ; utilisée par stopCurrentRequest() pour la couper depuis un autre thread. */
	private volatile HttpURLConnection currentConnection;

	@Inject
	public LlmClient(HttpUrlConnectionBuilder connectionBuilder, Settings settings) {
		this.connectionBuilder = connectionBuilder;
		this.settings = settings;
	}

	/**
	 * Liste des modèles exposés par l'endpoint (`GET /v1/models`).
	 */
	public List<String> listModels() throws IOException, InterruptedException, URISyntaxException {
		String url = settings.getEndpoint().replaceAll("/+$", "") + "/v1/models";
		HttpURLConnection conn = openConnection(url);
		conn.setRequestMethod("GET");
		conn.setRequestProperty("Authorization", "Bearer " + settings.getApiKey());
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

	/**
	 * Rendu incrémental : émet chaque chunk reçu (SSE) au caller via onEvent,
	 * jusqu'à `[DONE]` ou interruption.
	 */
	public List<Response> stream(Request request, Consumer<Sse> onEvent)
			throws IOException, InterruptedException, URISyntaxException {
		String url = settings.getEndpoint().replaceAll("/+$", "") + "/v1/chat/completions";
		HttpURLConnection conn = openConnection(url);

		try {
			String reqStr = gson.toJson(request);
			byte[] bytes = reqStr.getBytes(StandardCharsets.UTF_8);

			conn.setRequestMethod("POST");
			conn.setDoOutput(true);
			conn.setRequestProperty("Authorization", "Bearer " + settings.getApiKey());
			conn.setRequestProperty("stream", "true");
			conn.setRequestProperty("Connection", "close");
			conn.setRequestProperty("Content-Type", "application/json");
			conn.setRequestProperty("Content-Length", Integer.toString(bytes.length));

			streamingBody(conn, bytes);

			int code = conn.getResponseCode();
			if (code != 200) throw new IOException("HTTP " + code + ": " + readErrorBody(conn));

			currentConnection = conn;
			ResponseBuilder responses = new ResponseBuilder();
			try(BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
				SseReader sseReader = new SseReader(reader);
				Sse event;
				while ((event = sseReader.read()) != null) {
					responses.onSse(event);
					onEvent.accept(event);
				}
			} finally {
				currentConnection = null;
			}
			return responses.getResponses();
		} finally {
			conn.disconnect();
		}
	}

	/** Annule la requête HTTP en cours de génération depuis n'importe quel thread (ex: bouton Stop). */
	public void stopCurrentRequest() {
		HttpURLConnection conn = currentConnection;
		if (conn != null) try { conn.disconnect(); } catch (Exception ignore) {}
	}

	private HttpURLConnection openConnection(String url) throws IOException, URISyntaxException {
		return connectionBuilder.open(url);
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

}
