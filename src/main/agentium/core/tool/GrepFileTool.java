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
import org.eclipse.core.resources.IWorkspaceRoot;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.Path;
import org.eclipse.core.text.StringMatcher;

import agentium.core.model.request.Tool.Function.Parameters.Parameter;

public class GrepFileTool implements ITool {

	@Override
	public String doTooling(Map<String, Object> parameters) throws Exception {
		String queryText = (String) parameters.get("query");
		queryText = "*" + queryText + "*";
		StringMatcher query = new StringMatcher(queryText, true, false);
		query.usePrefixMatch();
		String path = (String) parameters.get("path");
		String extension = (String) parameters.getOrDefault("extension", "");

		IWorkspaceRoot root = ResourcesPlugin.getWorkspace().getRoot();
		IResource folder = null;
		try {
			folder = root.getFolder(new Path(path));
		} catch (Exception e) {
			folder = root.getProject(path.replaceAll("/", ""));
		}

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
							boolean found = false;
							while ((line = reader.readLine()) != null && !found) {
								if (query.match(line)) {
									results.add(file.getFullPath().toString());
									found = true;
								}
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

	@Override
	public String getDescription() {
		return "Search into projet files for text.";
	}

	@Override
	public Map<String, Parameter> getParameters() {
		Map<String, Parameter> parameters = new HashMap<>();
		parameters.put("query",
				Parameter.builder().string()
						.description("text to match with contains in content of any file (*, ? wildcard supported).")
						.build());
		parameters.put("path", Parameter.builder().string()
				.description("workspace-relative path to search in (ex: /Project/subfolder/)").build());
		parameters.put("extension",
				Parameter.builder().string().description("file extension, ex `java`.").build());
		return parameters;
	}

	@Override
	public List<String> getRequiredParameters() {
		return Arrays.asList("query", "path");
	}

}
