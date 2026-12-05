package agentium.preferences;

import org.eclipse.jface.preference.FieldEditorPreferencePage;
import org.eclipse.jface.preference.IntegerFieldEditor;
import org.eclipse.jface.preference.StringFieldEditor;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPreferencePage;
import org.eclipse.ui.preferences.ScopedPreferenceStore;

import agentium.core.config.Settings;

/**
 * Page de préférences Agentium : endpoint, clé API (masquée), modèle et paramètres réseau.
 * Écrit dans le store partagé du plugin (InstanceScope + id bundle) ; {@link Settings} relit ce même store
 * au démarrage pour alimenter le client IA.
 */
public class AgentiumPreferencePage
	extends FieldEditorPreferencePage
	implements IWorkbenchPreferencePage {

	public static final String PAGE_ID = "agentium.preferences.AgentiumPreferencePage"; //$NON-NLS-1$

	public AgentiumPreferencePage() {
		super(GRID);
		ScopedPreferenceStore store = new ScopedPreferenceStore(PreferenceConstants.SCOPE,
				PreferenceConstants.FILE_NAME);
		setPreferenceStore(store);
		setDescription("Configuration du client IA (endpoint, clé API et réseau)");
	}

	@Override
	public void createFieldEditors() {
		addField(new StringFieldEditor(PreferenceConstants.P_ENDPOINT, "Endpoint OpenAI-compatible:", getFieldEditorParent()));
		addField(new StringFieldEditor(PreferenceConstants.P_API_KEY, "Clé API (Bearer):", 16, getFieldEditorParent()));
//		addField(new StringFieldEditor(PreferenceConstants.P_MODEL, "Modèle:", getFieldEditorParent()));

		addField(new IntegerFieldEditor(PreferenceConstants.P_CONNECT_TIMEOUT_MS, "Timeout de connexion (ms):", getFieldEditorParent()));
		addField(new IntegerFieldEditor(PreferenceConstants.P_READ_TIMEOUT_MS, "Timeout de lecture (ms):", getFieldEditorParent()));
		addField(new IntegerFieldEditor(PreferenceConstants.P_MAX_RETRIES, "Nombre maximal de tentatives:", getFieldEditorParent()));
	}

	@Override
	public void init(IWorkbench workbench) {
	}

}
