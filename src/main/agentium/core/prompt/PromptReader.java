package agentium.core.prompt;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Arrays;
import java.util.List;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.ILog;
import org.eclipse.core.runtime.Platform;
import org.eclipse.e4.core.di.annotations.Creatable;

import agentium.core.config.Settings;
import agentium.core.context.Context;
import agentium.core.tool.file.FileReader;
import jakarta.inject.Inject;

@Creatable
public class PromptReader {
	private static final ILog lgger = Platform.getLog(PromptReader.class);

	private Settings settings;

	@Inject
	public PromptReader(Settings settings) {
		this.settings = settings;
	}

	public String readSystemPrompt() throws IOException {
		StringBuilder builder = readRaw("META-INF/system.prompt.md");
		return builder.toString();
	}

	public String readUserPrompt() throws IOException {
		String prefix = settings.getMode().name().toLowerCase();
		StringBuilder builder = readRaw("META-INF/" + prefix + ".user.prompt.md");
		return builder.toString();
	}

	private StringBuilder readRaw(String file) throws IOException {
		StringBuilder builder = new StringBuilder();
		try (InputStream is = Thread
				.currentThread()
				.getContextClassLoader()
				.getResourceAsStream(file);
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
			lgger.warn("Error while reading " + filename, e);
			return Arrays.asList("No AGENTS.md found in the project");
		}
	}

}
