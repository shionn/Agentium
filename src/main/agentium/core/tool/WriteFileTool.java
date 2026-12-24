package agentium.core.tool;

import java.nio.charset.Charset;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IFolder;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IWorkspaceRoot;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.NullProgressMonitor;

import agentium.core.mode.Mode;
import agentium.core.model.request.Tool.Function.Parameters.Parameter;
import agentium.core.tool.parameter.ParameterReader;

public class WriteFileTool implements ITool {

	@Override
	public String doTooling(Map<String, Object> parameters) throws Exception {
		IFile file = new ParameterReader(parameters).readFilePath();
		String content = new ParameterReader(parameters).readRequiredStringParam("content");
		createParentFolder(file);
		Charset charset = Charset.forName(file.getCharset());
		file.write(content.getBytes(charset), true, false, true, new NullProgressMonitor());
		return "File " + file.getFullPath().toString() + " writed.";
	}

	private void createParentFolder(IResource file) throws CoreException {
		IWorkspaceRoot root = ResourcesPlugin.getWorkspace().getRoot();
		IFile original = root.getFile(file.getFullPath());
		if (original.exists()) {
			throw new ToolExecutionException("Can not create folder '" + original.getFullPath() + "' is a file");
		}
		if (file.getParent() instanceof IFolder folder && !folder.exists()) {
			createParentFolder(folder);
			folder.create(true, true, new NullProgressMonitor());
		}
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
