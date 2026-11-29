package agentium.core.context;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import agentium.core.model.ChatMessage;

/**
 * Buffer d'historique partagé par tous les modes. Les messages produits dans un mode
 * subsistent après bascule vers un autre (Ask → Plan → Agent) et sont envoyés en
 * intégralité à chaque requête, sauf compression. Le changement de modèle ne le touche pas :
 * c'est une métadonnée, pas du contexte.
 */
public class HistoryBuffer {

	private final List<ChatMessage> messages = new ArrayList<>();

	public void add(ChatMessage message) {
		if (message == null || message.getContent() == null || message.getContent().isBlank()) {
			return;
		}
		messages.add(message);
	}

	public boolean isEmpty() { return messages.isEmpty(); }

	public List<ChatMessage> all() { return Collections.unmodifiableList(messages); }

	public int size() { return messages.size(); }

	/** Historique sans le dernier message en cours (le prompt utilisateur non encore envoyé). */
	public List<ChatMessage> withoutLast() {
		if (messages.isEmpty()) {
			return Collections.emptyList();
		}
		List<ChatMessage> copy = new ArrayList<>(messages.size());
		copy.addAll(messages.subList(0, messages.size() - 1));
		return copy;
	}

	public void clear() { messages.clear(); }

}
