package agentium.core.config;

/**
 * Configuration du client IA : endpoint OpenAI-compatible, clé Bearer et
 * paramètres de réseau (timeout/retry). UI-agnostic — à alimenter depuis les
 * préférences Eclipse.
 */
public class Settings {

	private String endpoint = "http://llama:8080";
	private String apiKey = "key-for-#!-ai-dev";
	private String model = "Ornith-1.5-9B-Q8_0";
	private int connectTimeoutMs = 15000;
	private int readTimeoutMs = 60000;
	private int maxRetries = 2;

	public void setEndpoint(String endpoint) {
		this.endpoint = endpoint.trim();
	}

	public String getEndpoint() {
		return endpoint;
	}

	public void setApiKey(String apiKey) {
		this.apiKey = apiKey;
	}

	public String getApiKey() {
		return apiKey;
	}

	public void setModel(String model) {
		this.model = model.trim();
	}

	public String getModel() {
		return model;
	}

	public void setConnectTimeoutMs(int connectTimeoutMs) {
		this.connectTimeoutMs = connectTimeoutMs;
	}

	public int getConnectTimeoutMs() {
		return connectTimeoutMs;
	}

	public void setReadTimeoutMs(int readTimeoutMs) {
		this.readTimeoutMs = readTimeoutMs;
	}

	public int getReadTimeoutMs() {
		return readTimeoutMs;
	}

	public void setMaxRetries(int maxRetries) {
		this.maxRetries = Math.max(0, maxRetries);
	}

	public int getMaxRetries() {
		return maxRetries;
	}

}
