package agentium.core.tool;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IFile;

import agentium.core.model.request.Tool.Function.Parameters.Parameter;
import agentium.core.tool.parameter.ParameterReader;

public class ReadFileTool implements ITool {

	@Override
	public String doTooling(Map<String, Object> parameters) throws Exception {
		int start = new ParameterReader(parameters).readIntParam("startLine", 1);
		int end = new ParameterReader(parameters).readIntParam("endLine", -1);
		IFile file = new ParameterReader(parameters).readFilePath();

		StringBuilder response = new StringBuilder();
		try (InputStream in = file.getContents(true);
				BufferedReader reader = new BufferedReader(new InputStreamReader(in, file.getCharset()))) {
			String line;
			int currrent = 1;
			while ((line = reader.readLine()) != null) {
				if (currrent >= start && (currrent <= end || end == -1)) {
					response.append(line).append('\n');
				}
				currrent++;
			}
		}
		return response.toString();
	}

	@Override
	public String getDescription() {
		return "Read a file from the Eclipse workspace.";
	}

	@Override
	public Map<String, Parameter> getParameters() {
		Map<String, Parameter> parameters = new HashMap<String, Parameter>();
		parameters
				.put("filePath",
						Parameter
								.builder()
								.string()
								.description("workspace-relative path (ex: /Project/subfolder/filename.ext)")
								.build());
		parameters
				.put("startLine",
						Parameter.builder().integer().description("first line, 1-based; 1 = first line").build());
		parameters
				.put("endLine", Parameter.builder().integer().description("last line, 1-based; -1 = end file").build());
		return parameters;
	}

	@Override
	public List<String> getRequiredParameters() {
		return Arrays.asList("filePath");
	}
}
