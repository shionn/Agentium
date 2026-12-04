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

	Ask("Ask", "Conseil & questions — lecture seule", Collections.emptyList()),
	Plan("Plan", "Élabore un plan (artefact), sans modifier le code", Collections.emptyList()),
	Agent("Agent", "Code : crée et modifie les fichiers du projet",
			Arrays.asList("create_file", "insert_edit_into_file"));

	private final String label;
	private final String description;
	private final List<String> tools;

	Mode(String label, String description, List<String> tools) {
		this.label = label;
		this.description = description;
		this.tools = Collections.unmodifiableList(tools);
	}

	public String getLabel() {
		return label;
	}

	public String getDescription() {
		return description;
	}

	public List<String> getTools() {
		return tools;
	}

	public boolean allowsToolConfiguration() {
		return !tools.isEmpty();
	}

}
