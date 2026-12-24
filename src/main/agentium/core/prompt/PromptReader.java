package agentium.core.prompt;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;

import org.eclipse.e4.core.di.annotations.Creatable;

@Creatable
public class PromptReader {

	public String readSystemPrompt() throws IOException {
		StringBuilder builder = new StringBuilder();
		try (InputStream is = Thread
				.currentThread()
				.getContextClassLoader()
				.getResourceAsStream("META-INF/ask.system.prompt.md");
				BufferedReader reader = new BufferedReader(new InputStreamReader(is))) {
			String line;
			while ((line = reader.readLine()) != null) {
				builder.append(line).append('\n');
			}
		}
		return builder.toString();
	}
}
