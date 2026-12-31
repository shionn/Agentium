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
import org.eclipse.core.runtime.Platform;
import org.eclipse.core.runtime.content.IContentType;
import org.eclipse.core.runtime.content.IContentTypeManager;
import org.eclipse.core.text.StringMatcher;

import agentium.core.model.request.Tool.Function.Parameters.Parameter;
import agentium.core.tool.parameter.ParameterReader;

public class GrepFileTool implements ITool {

	private static final String EXTENSION_DESCRIPTION = "file extension to filter on, ex `java`. Empty (default) = search all text files.";
	private static final int MAX_LINE_LENGTH = 500;
	private static final int MAX_FILE_MATCH = 20;
	private static final int MAX_RESULT = 100;
	private static final String DESCRIPTION = "Search for a text string inside file contents, recursively. Returns matching lines as "
			+ "'/Project/path:line - content', up to " + MAX_RESULT + " results (" + MAX_FILE_MATCH
			+ " per file, lines truncated at " + MAX_LINE_LENGTH + " chars). Use SearchFiles to find files by name.";
	private static final String QUERY_DESCRIPTION = "The text string to search for in file contents. Wildcards (*, ?) are supported, "
			+ "but a query made only of wildcards is rejected.";
	private static final String PATH_DESCRIPTION = "workspace-relative path to search in. `/`=in all workspace, `/Project/`=in the project, `/Project/subfolder/`=in project subfolder";

	@Override
	public String doTooling(Map<String, Object> parameters) throws Exception {
		StringMatcher query = readQuery(parameters);
		String extension = new ParameterReader(Tool.GrepFiles, parameters).readStringParam("extension", "");
		IResource folder = new ParameterReader(Tool.GrepFiles, parameters).readRessourcePath("path");

		List<String> results = new ArrayList<>();
		folder.accept(new IResourceVisitor() {

			@Override
			public boolean visit(IResource resource) throws CoreException {
				if (resource.isDerived()) {
					return false;
				}
				if (resource.getType() == IResource.FILE && haveWantedExtension(extension, resource)
						&& resource instanceof IFile file && isTextFile(file)) {
					readFile(query, results, file);
				}
				return results.size() < MAX_RESULT;
			}

			private boolean haveWantedExtension(String extension, IResource resource) {
				return extension.equalsIgnoreCase(resource.getFileExtension()) || "".equals(extension);
			}

			private boolean isTextFile(IFile file) {
				IContentTypeManager manager = Platform.getContentTypeManager();
				try (InputStream in = file.getContents(false)) {
					IContentType fileType = manager.findContentTypeFor(in, file.getName());
					IContentType textType = manager.getContentType(IContentTypeManager.CT_TEXT);
					return fileType != null && fileType.isKindOf(textType);
				} catch (IOException | CoreException e) {
					Platform.getLog(GrepFileTool.class).warn("Can not test file type " + file.getFullPath(), e);
					return false;
				}
			}

			private void readFile(StringMatcher query, List<String> results, IFile file) {
				try (InputStream in = file.getContents(true);
						BufferedReader reader = new BufferedReader(new InputStreamReader(in, file.getCharset()))) {
					String line;
					int current = 1;
					int matchOnFile = 0;
					int otherMatch = 0;
					while ((line = reader.readLine()) != null) {
						if (query.match(line)) {
							if (matchOnFile < MAX_FILE_MATCH && results.size() < MAX_RESULT) {
								line = truncateTooLongLine(line);
								results.add(file.getFullPath().toString() + ":" + current + " - " + line);
							} else {
								otherMatch++;
							}
							matchOnFile++;
						}
						current++;
					}
					if (otherMatch > 0) {
						results.add(otherMatch + " more matches in this file not shown.");
					}
				} catch (IOException | CoreException e) {
					Platform.getLog(GrepFileTool.class).warn("Can not read " + file.getFullPath(), e);
				}
			}

			private String truncateTooLongLine(String line) {
				if (line.length() > MAX_LINE_LENGTH) {
					line = line.substring(0, MAX_LINE_LENGTH) + "… (" + (line.length() - MAX_LINE_LENGTH)
							+ " more chars)";
				}
				return line;
			}
		});
		if (results.isEmpty()) {
			return "No match found";
		}
		return String.join("\n", results);
	}

	private StringMatcher readQuery(Map<String, Object> parameters) {
		String parameter = new ParameterReader(Tool.GrepFiles, parameters).readRequiredValuedStringParam("query");
		if (parameter.matches("[*?]*")) {
			throw new IllegalArgumentException(String.format("`%s` is not allowed for `query`", parameter));
		}
		return new StringMatcher("*" + parameter + "*", true, false);
	}

	@Override
	public String getDescription() {
		return DESCRIPTION;
	}

	@Override
	public Map<String, Parameter> getParameters() {
		Map<String, Parameter> parameters = new HashMap<>();
		parameters.put("query", Parameter.builder().string().description(QUERY_DESCRIPTION).build());
		parameters.put("path", Parameter.builder().string().description(PATH_DESCRIPTION).build());
		parameters.put("extension", Parameter.builder().string().description(EXTENSION_DESCRIPTION).build());
		return parameters;
	}

	@Override
	public List<String> getRequiredParameters() {
		return Arrays.asList("query", "path");
	}

}
