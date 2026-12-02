package agentium.core.client.stream;

import java.util.List;
import java.util.Map;


/** Événement SSE : un delta de token reçu pendant le streaming. */
public class StreamingEvent {

	private final String type;
	private final Map<String, Object> data;

	private StreamingEvent(String type, Map<String, Object> data) {
		this.type = type;
		this.data = data;
	}

	public static StreamingEvent from(Map<String, Object> event) {
		String type = event.get("type") != null ? String.valueOf(event.get("type")) : "message";
		return new StreamingEvent(type, event.isEmpty() ? Map.of() : event);
	}

	public String getType() {
		return type;
	}

	public Map<String, Object> getData() {
		return data;
	}

	/**
	 * Texte affiché d'un delta : concatène le reasoning (`reasoning_content`) et la
	 * réponse (`content`). Ormith émet du texte uniquement dans
	 * `reasoning_content`, jamais dans `content`.
	 */
	public String contentDelta() {
		Object choice = data.get("choices");
		if (choice instanceof List<?> list && !list.isEmpty()) {
			Map<?, ?> firstChoiceMap = (Map<?, ?>) list.get(0);
			Map<?, ?> deltaMap = ((Map<?, ?>) firstChoiceMap.get("delta"));
			StringBuilder sb = new StringBuilder();
			Object reasoning = deltaMap != null ? deltaMap.get("reasoning_content") : null;
			if (reasoning != null)
				sb.append(reasoning);
			// La phase réponse arrive dans des chunks sans reasoning_content (reasoning
			// déjà affiché par les chunks précédents) ; on lit donc `content` ici et on le
			// concatène directement au texte accumulé.
			// chunk de la phase réponse (reasoning_content absent) ; concaténation directe
			// avec le reasoning déjà affiché dans les chunks précédents
			Object content = deltaMap != null ? deltaMap.get("content") : null;
			if (content != null)
				sb.append(content);
			return sb.toString();
		}
		return "";
	}

	public boolean isDone() {
		return "done".equals(type);
	}
}
