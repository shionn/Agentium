package agentium.core.client.stream;

import java.io.BufferedReader;
import java.io.IOException;

public class SseReader {

	private final SseParser sseEventParser;
	private BufferedReader reader;

	public SseReader(BufferedReader reader) {
		this.sseEventParser = new SseParser();
		this.reader = reader;
	}

	public StreamingEvent read() throws IOException {
		// TODO
		/*
		 *     private static final Gson GSON = new GsonBuilder()
        .setStrictness(Strictness.STRICT)           // JSON invalide → erreur
        .setIgnoreUnknownFields(false)              // Champ JSON inconnu → erreur
        .create();
		 */
		String line = reader.readLine();
		if (line != null) {
			return sseEventParser.parse(line);
		}
		return null;
	}



}
