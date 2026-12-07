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
			if (line.isEmpty()) {
				return read();
			}
//			System.out.println(line);
			return sseEventParser.parse(line);
		}
		return null;
	}



}
