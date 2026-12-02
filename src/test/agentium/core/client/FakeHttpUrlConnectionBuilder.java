package agentium.core.client;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;

public class FakeHttpUrlConnectionBuilder extends HttpUrlConnectionBuilder {

	private List<String> lines = new ArrayList<>();

	public FakeHttpUrlConnectionBuilder() {
		super(new FakeSettings());
	}

	public FakeHttpUrlConnectionBuilder line(String line) {
		lines.add(line);
		return this;
	}

	@Override
	public HttpURLConnection open(String url) throws IOException {
		try {
			return new FakeHttpURLConnection(new URI(url).toURL(), lines);
		} catch (URISyntaxException e) {
			throw new IllegalStateException(e);
		}
	}

}
