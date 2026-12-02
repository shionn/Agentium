package agentium.core.client;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class FakeHttpURLConnection extends HttpURLConnection {

	private List<String> lines;
	private int responseCode = 200;

	public FakeHttpURLConnection(URL u, List<String> lines, int responseCode) {
		super(u);
		this.lines = lines;
		this.responseCode = responseCode;
	}

	@Override
	public void disconnect() {

	}

	@Override
	public boolean usingProxy() {
		return false;
	}

	@Override
	public void connect() throws IOException {

	}

	@Override
	public int getResponseCode() throws IOException {
		return responseCode;
	}

	@Override
	public InputStream getInputStream() throws IOException {
		StringBuilder content = new StringBuilder();
		lines.forEach(line -> content.append(line).append('\n'));
		return new ByteArrayInputStream(content.toString().getBytes(StandardCharsets.UTF_8));
	}

	@Override
	public OutputStream getOutputStream() throws IOException {
		return new ByteArrayOutputStream();
	}

}
