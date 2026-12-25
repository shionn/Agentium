package agentium.core.model.response.sse;

import java.io.BufferedReader;
import java.io.IOException;

public class SseReader {

	private final SseParser sseEventParser;
	private BufferedReader reader;

	public SseReader(BufferedReader reader) {
		this.sseEventParser = new SseParser();
		this.reader = reader;
	}

	public Sse read() throws IOException {
		String line = reader.readLine();
		if (line != null) {
			// Skip empty lines and SSE comment/keep-alive lines (llama.cpp sends ':' during
			// prompt processing, before the first token) — they carry no event.
			if (line.isEmpty() || isComment(line)) {
				return read();
			}
			return sseEventParser.parse(line);
		}
		return null;
	}

	/**
	 * SSE comment/keep-alive lines (starting with ':') carry no event and must be
	 * ignored.
	 */
	public boolean isComment(String line) {
		return line.startsWith(":");
	}

}
