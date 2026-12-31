package agentium.core.tool;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IFile;

import agentium.core.model.request.Tool.Function.Parameters.Parameter;
import agentium.core.tool.file.FileReader;
import agentium.core.tool.parameter.ParameterReader;

public class ReadFileTool implements ITool {

	private static final String DESCRIPTION = "Read a file from the workspace. Reads the whole file by default; "
			+ "use startLine/endLine to read a range of a large file. "
			+ "Use SearchFiles or GrepFiles to locate a file before reading it.";
	private static final String START_LINE_DESCRIPTION = "first line, 1-based. Default 1 (whole file).";
	private static final String END_LINE_DESCRIPTION = "last line, 1-based. Default -1 = end of file.";
	private static final String FILE_PATH_DESCRIPTION = "workspace-relative path of the file (ex: /Project/subfolder/filename.ext)";

	@Override
	public String doTooling(Map<String, Object> parameters) throws Exception {
		int start = new ParameterReader(Tool.ReadFile, parameters).readIntParam("startLine", 1);
		int end = new ParameterReader(Tool.ReadFile, parameters).readIntParam("endLine", -1);
		IFile file = new ParameterReader(Tool.ReadFile, parameters).readFilePath();
		return new FileReader().read(file, start, end);
	}

	@Override
	public String getDescription() {
		return DESCRIPTION;
	}

	@Override
	public Map<String, Parameter> getParameters() {
		Map<String, Parameter> parameters = new HashMap<String, Parameter>();
		parameters.put("filePath", Parameter.builder().string().description(FILE_PATH_DESCRIPTION).build());
		parameters.put("startLine", Parameter.builder().integer().description(START_LINE_DESCRIPTION).build());
		parameters.put("endLine", Parameter.builder().integer().description(END_LINE_DESCRIPTION).build());
		return parameters;
	}

	@Override
	public List<String> getRequiredParameters() {
		return Arrays.asList("filePath");
	}
}
