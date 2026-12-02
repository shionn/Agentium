package agentium.core.client;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;

public class FakeHttpUrlConnectionBuilder extends HttpUrlConnectionBuilder {

	private List<String> lines = new ArrayList<>();
	private int responseCode = 200;

	public FakeHttpUrlConnectionBuilder() {
		super(new FakeSettings());
	}

	public FakeHttpUrlConnectionBuilder line(String line) {
		lines.add(line);
		return this;
	}

	public FakeHttpUrlConnectionBuilder responseCode(int code) {
		this.responseCode = code;
		return this;
	}

	@Override
	public HttpURLConnection open(String url) throws IOException {
		try {
			return new FakeHttpURLConnection(new URI(url).toURL(), lines, responseCode);
		} catch (URISyntaxException e) {
			throw new IllegalStateException(e);
		}
	}

}
