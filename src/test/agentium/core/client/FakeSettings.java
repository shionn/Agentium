package agentium.core.client;

import java.io.IOException;

import agentium.core.config.Settings;
import agentium.core.mode.Mode;

/**
 * FakeSettings — Fake pour Settings dans les tests unitaires.
 * Retourne des valeurs fixes, pas de lecture des préférences.
 */
public class FakeSettings extends Settings {
	private String mode = Mode.Ask.name();

	@Override
	public String getEndpoint() {
		return "http://localhost:1234/v1";
	}

	@Override
	public String getApiKey() {
		return "test-api-key";
	}

	@Override
	public void setMode(String mode) throws IOException {
		this.mode = mode;
	}

	@Override
	public Mode getMode() {
		return Mode.valueOf(mode);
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

}
