package agentium.core.tool;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IWorkspaceRoot;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.Path;

import agentium.core.mode.Mode;
import agentium.core.model.request.Tool.Function.Parameters.Parameter;
import agentium.core.tool.file.FileWriter;
import agentium.core.tool.parameter.ParameterReader;

public class MoveFileTool implements ITool {
	private static final String DESCRIPTION = "Move or rename a file or folder in the workspace. "
			+ "The target path must not already exist.";
	private static final String SOURCE_DESCRIPTION = "workspace-relative path of the file or folder to move (ex: /Project/subfolder/old.txt)";
	private static final String TARGET_DESCRIPTION = "new workspace-relative path (ex: /Project/subfolder/new.txt)";

	@Override
	public String doTooling(Map<String, Object> parameters) throws Exception {
		IWorkspaceRoot root = ResourcesPlugin.getWorkspace().getRoot();
		Path sourcePath = new Path(
				new ParameterReader(Tool.MoveFile, parameters).readRequiredValuedStringParam("sourcePath"));
		Path targetPath = new Path(
				new ParameterReader(Tool.MoveFile, parameters).readRequiredValuedStringParam("targetPath"));
		IResource source = root.findMember(sourcePath);
		IResource target = root.findMember(targetPath);

		if (source == null) {
			throw new ToolExecutionException("Source [" + sourcePath.toString() + "] does not exist.");
		}
		if (target != null) {
			throw new ToolExecutionException("Target [" + targetPath.toString() + "] already exists.");
		}
		if (source.getType() == IResource.FOLDER && sourcePath.isPrefixOf(targetPath)) {
			throw new ToolExecutionException(
					"Cannot move folder [" + sourcePath + "] into itself or one of its descendants.");
		}
		new FileWriter().createParentFolder(root.getFile(targetPath));
		try {
			source.move(targetPath, true, new NullProgressMonitor());
		} catch (CoreException e) {
			throw new ToolExecutionException("Move failed: " + e.getMessage());
		}
		return "Resource moved to " + targetPath;
	}

	@Override
	public String getDescription() {
		return DESCRIPTION;
	}

	@Override
	public Map<String, Parameter> getParameters() {
		Map<String, Parameter> parameters = new HashMap<String, Parameter>();
		parameters.put("sourcePath", Parameter.builder().string().description(SOURCE_DESCRIPTION).build());
		parameters.put("targetPath", Parameter.builder().string().description(TARGET_DESCRIPTION).build());
		return parameters;
	}

	@Override
	public List<String> getRequiredParameters() {
		return Arrays.asList("sourcePath", "targetPath");
	}

	@Override
	public List<Mode> getModes() {
		return Arrays.asList(Mode.Agent);
	}

}
