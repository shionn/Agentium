package agentium.core.client;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class FakeHttpURLConnection extends HttpURLConnection {

	private List<String> lines;
	private int responseCode = 200;
	private int lineCount = 0;
	private int maxLines = Integer.MAX_VALUE;
	private String content;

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
		if (content == null) {
			content = new ArrayList<>(lines).stream()
				.takeWhile(l -> ++lineCount < maxLines)
				.map(l -> l + "\n")
				.reduce("", (a, b) -> a + b);
		}
		
		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		baos.write(content.getBytes(StandardCharsets.UTF_8));
		
		return new ByteArrayInputStream(baos.toByteArray());
	}

	@Override
	public OutputStream getOutputStream() throws IOException {
		return new ByteArrayOutputStream();
	}

}
