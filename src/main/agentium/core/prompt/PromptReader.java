package agentium.core.prompt;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Arrays;
import java.util.List;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.e4.core.di.annotations.Creatable;

import agentium.core.config.Settings;
import agentium.core.context.Context;
import agentium.core.tool.file.FileReader;
import jakarta.inject.Inject;

@Creatable
public class PromptReader {

	private Settings settings;

	@Inject
	public PromptReader(Settings settings) {
		this.settings = settings;
	}

	public String readSystemPrompt() throws IOException {
		StringBuilder builder = readRaw("system");
		return builder.toString();
	}

	public String readUserPrompt() throws IOException {
		StringBuilder builder = readRaw("user");
		return builder.toString();
	}

	private StringBuilder readRaw(String type) throws IOException {
		StringBuilder builder = new StringBuilder();
		String prefix = settings.getMode().name().toLowerCase();
		try (InputStream is = Thread
				.currentThread()
				.getContextClassLoader()
				.getResourceAsStream("META-INF/" + prefix + "." + type + ".prompt.md");
				BufferedReader reader = new BufferedReader(new InputStreamReader(is))) {
			String line;
			while ((line = reader.readLine()) != null) {
				line = line.replace("{PROJECT}", Context.getInstance().getProjectName());
				if ("{AGENT_MD_CONTENT}".equals(line)) {
					List<String> lines = readFile("AGENTS.md");
					lines.forEach(l -> builder.append(l).append('\n'));
				} else {
					builder.append(line).append('\n');
				}
			}
		}
		return builder;
	}

	private List<String> readFile(String filename) {
		try {
			return Arrays
					.asList(new FileReader()
							.read("/" + Context.getInstance().getProjectName() + "/.agentium/" + filename)
							.split("\n", -1));
		} catch (IOException | CoreException e) {
			return Arrays.asList("No AGENTS.md found in the project");
		}
	}

}
