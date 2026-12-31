package agentium.core.tool;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.NullProgressMonitor;

import agentium.core.mode.Mode;
import agentium.core.model.request.Tool.Function.Parameters.Parameter;
import agentium.core.tool.parameter.ParameterReader;

public class DeleteFileTool implements ITool {

	private static final String DESCRIPTION = "Delete a file from the workspace. Deletion is permanent (no trash). "
			+ "Files only - folders cannot be deleted.";
	private static final String FILE_PATH_DESCRIPTION = "workspace-relative path of the file to delete (ex: /Project/subfolder/filename.ext)";

	@Override
	public String doTooling(Map<String, Object> parameters) throws Exception {
		IFile file = new ParameterReader(Tool.DeleteFile, parameters).readFilePath();
		if (!file.exists()) {
			throw new ToolExecutionException("File " + file.getFullPath() + " does not exist.");
		}
		file.delete(true, true, new NullProgressMonitor());
		return "File " + file.getFullPath().toString() + " deleted.";
	}

	@Override
	public String getDescription() {
		return DESCRIPTION;
	}

	@Override
	public Map<String, Parameter> getParameters() {
		Map<String, Parameter> parameters = new HashMap<String, Parameter>();
		parameters.put("filePath", Parameter.builder().string().description(FILE_PATH_DESCRIPTION).build());
		return parameters;
	}

	@Override
	public List<String> getRequiredParameters() {
		return Arrays.asList("filePath");
	}

	@Override
	public List<Mode> getModes() {
		return Arrays.asList(Mode.Agent);
	}

}
