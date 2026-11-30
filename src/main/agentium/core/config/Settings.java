package agentium.core.config;

import agentium.preferences.PreferenceConstants;

import org.eclipse.ui.preferences.ScopedPreferenceStore;

/**
 * Configuration du client IA : endpoint OpenAI-compatible, clé Bearer et paramètres réseau (timeout/retry).
 * UI-agnostic — chaque getter lit la valeur dans le store de préférences à l'instant T, avec une valeur par défaut
 * en dur en cas d'absence. Aucun état à initialiser manuellement : pas de setters, pas de méthode de chargement.
 */
public class Settings {

	private final ScopedPreferenceStore store;

	public Settings(ScopedPreferenceStore store) {
		this.store = store;
	}

	public String getEndpoint() {
		return stringOrNull(store, PreferenceConstants.P_ENDPOINT);
	}

	public String getApiKey() {
		return stringOrNull(store, PreferenceConstants.P_API_KEY);
	}

	public String getModel() {
		return stringOrDefault(store, PreferenceConstants.P_MODEL, "Ornith-1.5-9B-Q8_0");
	}

	public int getConnectTimeoutMs() {
		return intOrDefault(store, PreferenceConstants.P_CONNECT_TIMEOUT_MS, 15000);
	}

	public int getReadTimeoutMs() {
		return intOrDefault(store, PreferenceConstants.P_READ_TIMEOUT_MS, 60000);
	}

	public int getMaxRetries() {
		return intOrDefault(store, PreferenceConstants.P_MAX_RETRIES, 2);
	}

	private static String stringOrNull(ScopedPreferenceStore store, String key) {
		String value = store.getString(key);
		return value == null || value.isEmpty() ? null : value;
	}

	private static String stringOrDefault(ScopedPreferenceStore store, String key, String def) {
		String value = store.getString(key);
		return (value == null || value.isEmpty()) ? def : value;
	}

	private static int intOrDefault(ScopedPreferenceStore store, String key, int def) {
		try {
			return store.getInt(key);
		} catch (IllegalArgumentException e) {
			return def; // valeur corrompue → défaut en dur
		}
	}

}
