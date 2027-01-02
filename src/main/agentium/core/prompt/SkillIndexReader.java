package agentium.core.prompt;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IFolder;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IResourceVisitor;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.Platform;
import org.eclipse.e4.core.di.annotations.Creatable;

import agentium.core.context.Context;
import agentium.core.tool.jdt.JdtFinder;

@Creatable
public class SkillIndexReader {

	private static final String HEADER = "Available skills (load the matching file with ReadFile when the request matches):";

	public List<String> readIndex() {
		List<String> lines = new ArrayList<>();
		lines.add(HEADER);
		if (Context.getInstance().getProjectName() != null) {
			IFolder skillsFolder = new JdtFinder()
					.retreiveFolder(Context.getInstance().getProjectName(), ".agentium/skills");
			if (skillsFolder.exists()) {
				try {
					skillsFolder.accept(new IResourceVisitor() {
						@Override
						public boolean visit(IResource resource) throws CoreException {
							if (resource instanceof IFile file && resource.getName().endsWith(".md")) {
								lines.add(readSkill(file));
							}
							return true;
						}
					}, IResource.DEPTH_ONE, false);
				} catch (CoreException e) {
					Platform.getLog(SkillIndexReader.class).error("Can not read skill index ", e);
				}
			}
		}
		return lines;
	}

	private String readSkill(IFile file) throws CoreException {
		String content = file.readString();
		String name = null;
		String description = null;
		boolean inFrontMatter = false;
		boolean endFrontMatter = false;
		Iterator<String> lines = Arrays.asList(content.split("\n")).iterator();
		while (!endFrontMatter && lines.hasNext()) {
			String line = lines.next();
			if (line.equals("---")) {
				if (inFrontMatter) {
					endFrontMatter = true;
				} else {
					inFrontMatter = true;
				}
			}
			if (inFrontMatter) {
				if (line.startsWith("name: ")) {
					name = line.replace("name: ", "");
				}
				if (line.startsWith("description: ")) {
					description = line.replace("description: ", "");
				}
			}
		}
		if (name == null) {
			name = file.getName().replace(".md", "");
		}
		if (description == null) {
			description = "no description";
		}
		return buildSkillLine(file, name, description);
	}

	private String buildSkillLine(IFile file, String skillName, String description) {
		return "- " + skillName + " (" + file.getFullPath().toString() + ") — " + description;
	}

}
