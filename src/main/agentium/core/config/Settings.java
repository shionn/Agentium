package agentium.core.config;

import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.e4.core.di.annotations.Creatable;
import org.eclipse.ui.preferences.ScopedPreferenceStore;
import org.osgi.framework.FrameworkUtil;

import agentium.preferences.PreferenceConstants;
import jakarta.annotation.PostConstruct;

/**
 * Configuration du client IA : endpoint OpenAI-compatible, clé Bearer et paramètres réseau (timeout/retry).
 * UI-agnostic — chaque getter lit la valeur dans le store de préférences à l'instant T, avec une valeur par défaut
 * en dur en cas d'absence. Aucun état à initialiser manuellement : pas de setters, pas de méthode de chargement.
 */
@Creatable
public class Settings {

	private ScopedPreferenceStore store;

	@PostConstruct
	public void init() {
		this.store = new ScopedPreferenceStore(InstanceScope.INSTANCE,
				String.valueOf(FrameworkUtil.getBundle(getClass()).getBundleId()));
	}

	public String getEndpoint() {
		return stringOrNull(PreferenceConstants.P_ENDPOINT);
	}

	public String getApiKey() {
		return stringOrNull(PreferenceConstants.P_API_KEY);
	}

	public String getModel() {
		return stringOrDefault(PreferenceConstants.P_MODEL, "Ornith-1.5-9B-Q8_0");
	}

	public int getConnectTimeoutMs() {
		return intOrDefault(PreferenceConstants.P_CONNECT_TIMEOUT_MS, 15000);
	}

	public int getReadTimeoutMs() {
		return intOrDefault(PreferenceConstants.P_READ_TIMEOUT_MS, 60000);
	}

	public int getMaxRetries() {
		return intOrDefault(PreferenceConstants.P_MAX_RETRIES, 2);
	}

	private String stringOrNull(String key) {
		String value = store.getString(key);
		return value == null || value.isEmpty() ? null : value;
	}

	private String stringOrDefault(String key, String def) {
		String value = store.getString(key);
		return (value == null || value.isEmpty()) ? def : value;
	}

	private int intOrDefault(String key, int def) {
		try {
			return store.getInt(key);
		} catch (IllegalArgumentException e) {
			return def; // valeur corrompue → défaut en dur
		}
	}

}
