package agentium.core.tool.file;

import java.nio.charset.Charset;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IFolder;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IWorkspaceRoot;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.NullProgressMonitor;

import agentium.core.tool.ToolExecutionException;

public class FileWriter {

	public void write(IFile file, String content) throws CoreException {
		createParentFolder(file);
		Charset charset = Charset.forName(file.getCharset());
		file.write(content.getBytes(charset), true, false, true, new NullProgressMonitor());
	}

	public void createParentFolder(IResource file) throws CoreException {
		if (file.getParent() instanceof IFolder folder && !folder.exists()) {
			IWorkspaceRoot root = ResourcesPlugin.getWorkspace().getRoot();
			IFile original = root.getFile(folder.getFullPath());
			if (original.exists()) {
				throw new ToolExecutionException("Can not create folder '" + original.getFullPath() + "' is a file");
			}
			createParentFolder(folder);
			folder.create(true, true, new NullProgressMonitor());
		}
	}

}
