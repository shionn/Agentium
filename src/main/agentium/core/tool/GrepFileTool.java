package agentium.core.tool;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IResourceVisitor;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.text.StringMatcher;

import agentium.core.model.request.Tool.Function.Parameters.Parameter;
import agentium.core.tool.parameter.ParameterReader;

public class GrepFileTool implements ITool {

	private static final int MAX_RESULT = 100;

	@Override
	public String doTooling(Map<String, Object> parameters) throws Exception {
		StringMatcher query = readQuery(parameters);
		String extension = new ParameterReader(parameters).readStringParam("extension", "");
		IResource folder = new ParameterReader(parameters).readRessourcePath("path");

		List<String> results = new ArrayList<>();
		folder.accept(new IResourceVisitor() {

			@Override
			public boolean visit(IResource resource) throws CoreException {
				if (resource.isDerived()) {
					return false;
				}
				if (resource.getType() == IResource.FILE) {
					if (extension.equalsIgnoreCase(resource.getFileExtension()) || "".equals(extension)) {
						IFile file = (IFile) resource;
						try (InputStream in = file.getContents(true);
								BufferedReader reader = new BufferedReader(
										new InputStreamReader(in, file.getCharset()))) {
							String line;
							int current = 1;
							while ((line = reader.readLine()) != null && results.size() < MAX_RESULT) {
								if (query.match(line)) {
									results.add(file.getFullPath().toString() + ":" + current + " - " + line);
								}
								current++;
							}
						} catch (IOException e) {
							throw new IllegalStateException(e);
						}
					}
				}
				return true;
			}
		});

		return results.toString();
	}

	private StringMatcher readQuery(Map<String, Object> parameters) {
		String parameter = new ParameterReader(parameters).readRequiredValuedStringParam("query");
		if (parameter.matches("[*?]*")) {
			throw new IllegalArgumentException(String.format("`%s` is not allowed for `query`", parameter));
		}
		return new StringMatcher("*" + parameter + "*", true, false);
	}

	@Override
	public String getDescription() {
		return "Searches for text within project files, limited to the first " + MAX_RESULT + " results.";
	}

	@Override
	public Map<String, Parameter> getParameters() {
		Map<String, Parameter> parameters = new HashMap<>();
		parameters.put("query",
				Parameter.builder().string()
						.description(
								"The text string to search for, which must be contained in the content of any file. Wildcards (*, ?) are supported.")
						.build());
		parameters.put("path", Parameter.builder().string()
				.description(PATH_DESCRIPTION)
				.build());
		parameters.put("extension",
				Parameter.builder().string().description("file extension, ex `java`.").build());
		return parameters;
	}

	@Override
	public List<String> getRequiredParameters() {
		return Arrays.asList("query", "path");
	}

}
