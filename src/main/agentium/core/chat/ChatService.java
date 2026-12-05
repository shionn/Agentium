package agentium.core.chat;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import org.eclipse.e4.core.di.annotations.Creatable;

import agentium.core.client.LlmClient;
import agentium.core.client.stream.Sse;
import agentium.core.client.stream.Sse.Choice;
import agentium.core.client.stream.Sse.Delta;
import agentium.core.config.Settings;
import agentium.core.mode.Mode;
import agentium.core.model.Request;
import agentium.core.model.Request.Message;
import agentium.core.model.Request.TextContent;
import jakarta.inject.Inject;

/**
 * Service de chat en streaming : encapsule {@link Settings}, le {@link LlmClient} et l'assemblage des messages.
 * La génération est lue token-par-token (SSE) ; chaque delta est renvoyé au caller via un callback, ce qui permet
 * un rendu incrémental dans l'UI et une interruption propre par stopCurrentRequest().
 */
@Creatable
public class ChatService {

	private Settings settings;
	private LlmClient client;

	private List<Message> history = new ArrayList<Request.Message>();

	@Inject
	public void init(LlmClient client, Settings settings) {
		this.client = client;
		this.settings = settings;
	}

	public List<String> listModels() throws IOException, InterruptedException {
		return client.listModels();
	}

	public void chat(String userMessage, Consumer<Sse> onDelta) throws Exception {
		if (history.isEmpty()) {
			history.add(new Message("system", new TextContent(systemPrompt(settings.getMode()))));
		}
		history.add(new Message("user", new TextContent(userMessage)));
		// TODO Tooling (history systeme)
		Request request = builldRequest();

		client.stream(request, sse -> onDelta(sse, onDelta));
	}

	private Request builldRequest() {
		return Request.builder().model(settings.getModel()).messages(history).stream(true).build();
	}

	private String systemPrompt(Mode mode) {
		StringBuilder sb = new StringBuilder();
		switch (mode) {
		case Ask:
			sb
					.append("Tu es un assistant IA de conseil technique, style Copilot.")
					.append("\nRéponds par des explications claires et concises. Tu n'édites ni ne crées aucun fichier : tes réponses sont du conseil uniquement.")
					.append("\nSi l'utilisateur demande une modification de code, propose la sous forme d'étapes à suivre plutôt que de les appliquer.");
			break;
		case Plan:
			sb
					.append("Tu es un planificateur systématique. Décompose la tâche en étapes ordonnées et vérifiables.")
					.append("\nProduis ton plan comme artefact texte (objectif, liste d'étapes avec cases à cocher, critères d'acceptation).")
					.append("\nNe modifie aucun fichier source du projet : tu ne fais qu'écrire le plan.");
			break;
		case Agent:
			sb
					.append("Tu es un développeur agent. Crée et modifie directement les fichiers du projet demandés.")
					.append("\nUtilise les outils de création/modification de fichiers disponibles pour appliquer tes changements.")
					.append("\nSois précis sur les chemins relatifs au workspace ; respecte les conventions du projet.");
			break;
		default:
			sb.append("Assistant Agentium.");
		}
		return sb.toString();
	}

	public void onDelta(Sse sse, Consumer<Sse> delegate) {
		if (!sse.isDone()) {
			Message message = history.get(history.size()-1);
			if (!"assistant".equals(message.getRole())) {
				message = new Message("assistant", new TextContent(""));
				history.addLast(message);
			}
			String delta = sse
					.getChoices()
					.stream()
					.map(Choice::getDelta)
					.map(Delta::getReasoningContent)
					.filter(Objects::nonNull)
					.reduce("", (a, b) -> a + b);
			delta += sse
					.getChoices()
					.stream()
					.map(Choice::getDelta)
					.map(Delta::getContent)
					.filter(Objects::nonNull)
					.reduce("", (a, b) -> a + b);
			TextContent content = (TextContent) message.getContent().get(0);
			content.setText(content.getText() + delta);
			
		}
		delegate.accept(sse);
	}

	/** Annule la requête de génération en cours (bouton Stop : coupe le socket, garde l'historique accumulé). */
	public void stopCurrentRequest() { client.stopCurrentRequest(); }

	public void clearHistory() {
		this.history.clear();
	}


}
