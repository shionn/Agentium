package agentium.core.tool.jdt;

import java.util.Arrays;

import org.eclipse.core.resources.IFolder;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.jdt.core.IJavaProject;
import org.eclipse.jdt.core.ILocalVariable;
import org.eclipse.jdt.core.IMethod;
import org.eclipse.jdt.core.IType;
import org.eclipse.jdt.core.JavaCore;
import org.eclipse.jdt.core.JavaModelException;
import org.eclipse.jdt.core.Signature;

import agentium.core.tool.ToolExecutionException;

public class JdtFinder {

	public IJavaProject findProject(String projectName) {
		IProject project = ResourcesPlugin.getWorkspace().getRoot().getProject(projectName);
		if (project == null || !project.exists()) {
			throw new ToolExecutionException("Project [" + projectName + "] does not exist.");
		}
		if (!project.isOpen()) {
			throw new ToolExecutionException("Project [" + projectName + "] is closed.");
		}
		return JavaCore.create(project);
	}

	public IType retreiveType(IJavaProject project, String className) throws JavaModelException {
		IType type = project.findType(className);
		if (type == null) {
			throw new IllegalStateException("class " + className + " not found");
		}
		return type;
	}

	public IMethod retreiveMethod(IJavaProject project, String methodeRef) throws JavaModelException {
		String typeName = methodeRef.substring(0, methodeRef.indexOf('#'));
		String methodeName = methodeRef.substring(methodeRef.indexOf('#') + 1, methodeRef.indexOf('('));
		String[] args = Arrays
				.stream(methodeRef.substring(methodeRef.indexOf('(') + 1, methodeRef.indexOf(')')).split(","))
				.map(String::trim)
				.filter(s -> !s.isEmpty())
				.map(s -> Signature.getSimpleName(s))
				.map(s -> Signature.createTypeSignature(s, false))
				.toArray(s -> new String[s]);
		IType type = retreiveType(project, typeName);
		IMethod method = type.getMethod(methodeName, args);
		if (!method.exists()) {
			IMethod[] methods = type.getMethods();
			method = Arrays.stream(methods).filter(m -> {
				boolean match = m.getElementName().equals(methodeName) && m.getNumberOfParameters() == args.length;
				if (match) {
					for (int i = 0; i < args.length; i++) {
						try {
							ILocalVariable iLocalVariable = m.getParameters()[i];
							String typeSignature = iLocalVariable.getTypeSignature();
							typeSignature = typeSignature.replaceAll("<.*>", "");
							match = match && typeSignature.equals(args[i]);
						} catch (JavaModelException e) {
							throw new IllegalStateException(e);
						}
					}
				}
				return match;
			}).findAny().orElse(null);
		}
		if (method == null) {
			throw new IllegalStateException("method " + methodeRef + " not found");
		}
		return method;
	}

	public IFolder retreiveFolder(String projectName, String folder) {
		IProject project = ResourcesPlugin.getWorkspace().getRoot().getProject(projectName);
		return project.getFolder(folder);
	}

}
