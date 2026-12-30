package agentium.core.tool;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IFile;

import agentium.core.mode.Mode;
import agentium.core.model.request.Tool.Function.Parameters.Parameter;
import agentium.core.tool.file.FileWriter;
import agentium.core.tool.parameter.ParameterReader;

public class WriteFileTool implements ITool {

	@Override
	public String doTooling(Map<String, Object> parameters) throws Exception {
		IFile file = new ParameterReader(Tool.WriteFile, parameters).readFilePath();
		String content = new ParameterReader(Tool.WriteFile, parameters).readRequiredStringParam("content");
		new FileWriter().write(file, content);
		return "File " + file.getFullPath().toString() + " written.";
	}

	@Override
	public String getDescription() {
		return "Write file to workspace. Creates parent dirs and overwrites if exists.";
	}

	@Override
	public Map<String, Parameter> getParameters() {
		Map<String, Parameter> parameters = new HashMap<String, Parameter>();
		parameters.put("filePath", Parameter.builder().string()
				.description("workspace-relative path (ex: /Project/subfolder/filename.ext)").build());
		parameters.put("content", Parameter.builder().string().build());
		return parameters;
	}

	@Override
	public List<String> getRequiredParameters() {
		return Arrays.asList("filePath", "content");
	}

	@Override
	public List<Mode> getModes() {
		return Arrays.asList(Mode.Agent);
	}

}
