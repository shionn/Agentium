package agentium.core.mode;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Modes de l'assistant : Ask (lecture seule), Plan (artefact, sans édition) et
 * Agent (édition de fichiers). Définit le nom, la description affichée et les
 * outils autorisés. Aucun outil d'écriture n'est jamais envoyé en Ask/Plan.
 */
public enum Mode {

	Ask("Ask", "Conseil & questions — lecture seule", "Tu es un assistant IA de conseil technique, style Copilot. "
			+ "Réponds par des explications claires et concises.Tu n'édites ni ne crées aucun fichier : tes réponses sont du conseil uniquement. "
			+ "Si l'utilisateur demande une modification de code, propose la sous forme d'étapes à suivre plutôt que de les appliquer.",
			Collections.emptyList()),
	Plan("Plan", "Élabore un plan (artefact), sans modifier le code",
			"Tu es un planificateur systématique. Décompose la tâche en étapes ordonnées et vérifiables. "
					+ "Produis ton plan comme artefact texte (objectif, liste d'étapes avec cases à cocher, critères d'acceptation). "
					+ "Ne modifie aucun fichier source du projet : tu ne fais qu'écrire le plan.",
			Collections.emptyList()),
	Agent("Agent", "Code : crée et modifie les fichiers du projet",
			"Tu es un développeur agent. Crée et modifie directement les fichiers du projet demandés. "
					+ "Utilise les outils de création/modification de fichiers disponibles pour appliquer tes changements. "
					+ "Sois précis sur les chemins relatifs au workspace ; respecte les conventions du projet.",
			Arrays.asList("create_file", "insert_edit_into_file"));

	private final String label;
	private final String description;
	private final String prompt;
	private final List<String> tools;

	Mode(String label, String description, String prompt, List<String> tools) {
		this.label = label;
		this.description = description;
		this.prompt = prompt;
		this.tools = Collections.unmodifiableList(tools);
	}

	public String getLabel() {
		return label;
	}

	public String getDescription() {
		return description;
	}

	public String getPrompt() {
		return prompt;
	}

	public List<String> getTools() {
		return tools;
	}

	public boolean allowsToolConfiguration() {
		return !tools.isEmpty();
	}

}
