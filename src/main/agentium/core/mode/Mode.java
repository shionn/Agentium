package agentium.core.mode;

import java.util.Arrays;
import java.util.List;

import agentium.core.tool.Tool;

/**
 * Modes de l'assistant : Ask (lecture seule), Plan (artefact, sans édition) et
 * Agent (édition de fichiers). Définit le nom, la description affichée et les
 * outils autorisés. Aucun outil d'écriture n'est jamais envoyé en Ask/Plan.
 */
public enum Mode {

	Ask("Ask", "Conseil & questions — lecture seule"),
	Plan("Plan", "Élabore un plan (artefact), sans modifier le code"),
	Agent("Agent", "Code : crée et modifie les fichiers du projet"),
	Conductor("Conductor", "Orchestre l'humain comme un agent codeur");

	private final String label;
	private final String description;

	Mode(String label, String description) {
		this.label = label;
		this.description = description;
	}

	public String getLabel() {
		return label;
	}

	public String getDescription() {
		return description;
	}

	public List<Tool> getTools() {
		return Arrays.asList(Tool.values()).stream().filter(t -> t.getModes().contains(this)).toList();
	}

}
