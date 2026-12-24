package agentium.core.prompt;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;

import org.eclipse.e4.core.di.annotations.Creatable;

import agentium.core.config.Settings;

@Creatable
public class PromptReader {

	private Settings settings;

	public PromptReader(Settings settings) {
		this.settings = settings;
	}

	public String readSystemPrompt() throws IOException {
		StringBuilder builder = new StringBuilder();
		String prefix = settings.getMode().name().toLowerCase();
		try (InputStream is = Thread
				.currentThread()
				.getContextClassLoader()
				.getResourceAsStream("META-INF/" + prefix + ".system.prompt.md");
				BufferedReader reader = new BufferedReader(new InputStreamReader(is))) {
			String line;
			while ((line = reader.readLine()) != null) {
				builder.append(line).append('\n');
			}
		}
		return builder.toString();
	}
}
