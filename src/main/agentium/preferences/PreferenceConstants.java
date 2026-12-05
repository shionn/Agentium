package agentium.preferences;

import org.eclipse.core.runtime.preferences.ConfigurationScope;
import org.eclipse.core.runtime.preferences.IScopeContext;

/**
 * Constantes des clés de préférence du plugin (noms internes, non exposés à l'UI).
 */
public class PreferenceConstants {

	public static final IScopeContext SCOPE = ConfigurationScope.INSTANCE;
	public static final String FILE_NAME = "agentium";

	// Agentium — client IA
	public static final String P_ENDPOINT = "agentium.endpoint";
	public static final String P_API_KEY = "agentium.apiKey";
	public static final String P_MODEL = "agentium.model";
	public static final String P_MODE = "agentium.mode";
	public static final String P_CONNECT_TIMEOUT_MS = "agentium.connectTimeoutMs";
	public static final String P_READ_TIMEOUT_MS = "agentium.readTimeoutMs";
	public static final String P_MAX_RETRIES = "agentium.maxRetries";


}
