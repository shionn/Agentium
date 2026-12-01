package agentium.core.client;

import agentium.core.config.Settings;

/**
 * FakeSettings — Fake pour Settings dans les tests unitaires.
 * Retourne des valeurs fixes, pas de lecture des préférences.
 */
public class FakeSettings extends Settings {

	@Override
	public String getEndpoint() {
		return "http://localhost:1234/v1";
	}

	@Override
	public String getApiKey() {
		return "test-api-key";
	}

	@Override
	public String getModel() {
		return "test-model";
	}

	@Override
	public int getConnectTimeoutMs() {
		return 10000;
	}

	@Override
	public int getReadTimeoutMs() {
		return 30000;
	}

	@Override
	public int getMaxRetries() {
		return 3;
	}

}
