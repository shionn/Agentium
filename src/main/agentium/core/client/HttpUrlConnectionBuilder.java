package agentium.core.client;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URISyntaxException;

import org.eclipse.e4.core.di.annotations.Creatable;

import agentium.core.config.Settings;
import jakarta.inject.Inject;

@Creatable
public class HttpUrlConnectionBuilder {

	private final Settings settings;

	@Inject
	public HttpUrlConnectionBuilder(Settings settings) {
		this.settings = settings;
	}

	public HttpURLConnection open(String url) throws IOException, URISyntaxException {
		// rejette une durée <= 0 (PT0S)
		int connectTimeoutMs = Math.max(1, settings.getConnectTimeoutMs());
		HttpURLConnection conn = (HttpURLConnection) new URI(url).toURL().openConnection();
		conn.setConnectTimeout(connectTimeoutMs);
		// un valeur de 0 provoque une exception
		conn.setReadTimeout(Math.max(1, settings.getReadTimeoutMs()));
		return conn;
	}

}
