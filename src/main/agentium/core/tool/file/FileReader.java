package agentium.core.tool.file;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.CoreException;

public class FileReader {

	public String read(IFile file) throws IOException, CoreException {
		return read(file, 1, -1);
	}

	public String read(IFile file, int start, int end) throws IOException, CoreException {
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

}
