package agentium.core.tool.file;

import java.nio.charset.Charset;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.NullProgressMonitor;

public class FileWriter {

	public void write(IFile file, String content) throws CoreException {
		Charset charset = Charset.forName(file.getCharset());
		file.write(content.getBytes(charset), true, false, true, new NullProgressMonitor());
	}

}
