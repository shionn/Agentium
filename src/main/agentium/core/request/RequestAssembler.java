package agentium.core.request;

import java.util.ArrayList;
import java.util.List;

import agentium.core.context.HistoryBuffer;
import agentium.core.mode.Mode;
import agentium.core.model.ChatMessage;

/**
 * Assemble la liste `messages` envoyée à l'endpoint : un message système en tête (prompt du
 * mode + conventions injectées) puis tout l'historique client. Le plan d'un mode Plan vit sur
 * disque, jamais dans ce buffer, pour ne pas créer de boucle d'édition infinie.
 */
public class RequestAssembler {

	/** Contexte externe à coller après le prompt système (conventions AGENTS.md, skills). */
	public interface ConventionSource {
		List<String> lines();
	}

	private final List<ConventionSource> sources = new ArrayList<>();

	public void addContext(ConventionSource source) { if (source != null) sources.add(source); }

	/** Prompt système par mode. Ask/Plan : lecture seule ; Agent : développeur + outils. */
	public String systemPrompt(Mode mode) {
		StringBuilder sb = new StringBuilder();
		switch (mode) {
			case Ask:
				sb.append("Tu es un assistant IA de conseil technique, style Copilot.")
				  .append("\nRéponds par des explications claires et concises. Tu n'édites ni ne crées aucun fichier : tes réponses sont du conseil uniquement.")
				  .append("\nSi l'utilisateur demande une modification de code, propose la sous forme d'étapes à suivre plutôt que de les appliquer.");
				break;
			case Plan:
				sb.append("Tu es un planificateur systématique. Décompose la tâche en étapes ordonnées et vérifiables.")
				  .append("\nProduis ton plan comme artefact texte (objectif, liste d'étapes avec cases à cocher, critères d'acceptation).")
				  .append("\nNe modifie aucun fichier source du projet : tu ne fais qu'écrire le plan.");
				break;
			case Agent:
				sb.append("Tu es un développeur agent. Crée et modifie directement les fichiers du projet demandés.")
				  .append("\nUtilise les outils de création/modification de fichiers disponibles pour appliquer tes changements.")
				  .append("\nSois précis sur les chemins relatifs au workspace ; respecte les conventions du projet.");
				break;
			default:
				sb.append("Assistant Agentium.");
		}
		return sb.toString();
	}

	public List<ChatMessage> build(Mode mode, HistoryBuffer history) {
		List<String> injected = new ArrayList<>();
		for (ConventionSource source : sources) {
			injected.addAll(source.lines());
		}

		StringBuilder systemText = new StringBuilder(systemPrompt(mode));
		if (!injected.isEmpty()) {
			systemText.append("\n\nContexte du projet à respecter dans tes réponses :").append('\n');
			for (String line : injected) {
				systemText.append(' ').append(line).append('\n');
			}
		}

		List<ChatMessage> messages = new ArrayList<>();
		ChatMessage system = new ChatMessage();
		system.setRole("system");
		system.setType(ChatMessage.Type.REASONING);
		system.setContent(systemText.toString());
		messages.add(system);

		if (!history.isEmpty()) {
			history.all().forEach(messages::add);
		}
		return messages;
	}

}
