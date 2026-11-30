package agentium.preferences;

import org.eclipse.core.runtime.preferences.AbstractPreferenceInitializer;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.ui.preferences.ScopedPreferenceStore;
import org.osgi.framework.FrameworkUtil;


/**
 * Initialise les valeurs par défaut des préférences du plugin.
 */
public class PreferenceInitializer extends AbstractPreferenceInitializer {

	@Override
	public void initializeDefaultPreferences() {
		ScopedPreferenceStore store = new ScopedPreferenceStore(InstanceScope.INSTANCE, String.valueOf(FrameworkUtil.getBundle(getClass()).getBundleId()));

		store.setDefault(PreferenceConstants.P_ENDPOINT, "http://llama:8080");
		store.setDefault(PreferenceConstants.P_MODEL, "Ornith-1.5-9B-Q8_0");
		store.setDefault(PreferenceConstants.P_CONNECT_TIMEOUT_MS, 15000);
		store.setDefault(PreferenceConstants.P_READ_TIMEOUT_MS, 60000);
		store.setDefault(PreferenceConstants.P_MAX_RETRIES, 2);
	}

}
