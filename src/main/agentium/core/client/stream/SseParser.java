package agentium.core.client.stream;

import java.util.Map;

import org.eclipse.e4.core.di.annotations.Creatable;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;


@Creatable
public class SseParser {

	private final Gson gson = new GsonBuilder().setStrictness(com.google.gson.Strictness.STRICT).create();

	public StreamingEvent parse(String data) {
//		System.out.println(data);
		Map<String, Object> event = new java.util.LinkedHashMap<>();
		if (data.startsWith("event:")) {
			event.put("type", String.valueOf(data.substring(6).trim()));
		}
		if (data.startsWith("data:")) {
			data = data.substring(5).trim();
			Sse sse = gson.fromJson(data, Sse.class);
			if (data.isEmpty() || "[DONE]".equals(data)) {
				event.put("type", "done");
			} else {
				try {
					// data est déjà le JSON pur (préfixe "data:" retiré par stream(), L81-82) ; aucun substring ici
					Map<String, Object> parsed = parseJson(data.trim());
					event.putAll(parsed);
				} catch (RuntimeException e) {
					throw new IllegalStateException("Événement SSE invalide : " + data, e);
				}
			}
		}
		// data est déjà le JSON pur (préfixe "data:" retiré par stream(), L81-82) ; on ne recoupe plus ici pour ne pas tronquer le corps
		return StreamingEvent.from(event);
	}

	private Map<String, Object> parseJson(String body) {
		return gson.fromJson(body, new com.google.gson.reflect.TypeToken<Map<String, Object>>() {}.getType());
	}

}
