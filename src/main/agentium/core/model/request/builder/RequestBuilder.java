package agentium.core.model.request.builder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.runtime.Adapters;
import org.eclipse.e4.core.di.annotations.Creatable;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.ISelectionService;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;

import agentium.core.chat.History;
import agentium.core.config.Settings;
import agentium.core.model.request.Content;
import agentium.core.model.request.Content.TextContent;
import agentium.core.model.request.Message;
import agentium.core.model.request.Request;
import agentium.core.model.request.Tool;
import agentium.core.model.request.Tool.Function;
import agentium.core.model.request.Tool.Function.Parameters;
import agentium.core.tool.ITool;
import jakarta.inject.Inject;

@Creatable
public class RequestBuilder {

	private Settings settings;
	private History history;

	@Inject
	public RequestBuilder(History history, Settings settings) {
		this.history = history;
		this.settings = settings;
	}

	public Request build(String userMessage) {
		if (history.isEmpty()) {
			history.add(new Message("system", new TextContent(settings.getMode().getPrompt())));
		}
		if (userMessage != null) {
			history.add(buildUserMessage(userMessage));
		}
		return Request
				.builder()
				.model(settings.getModel())
				.messages(history.list())
				.tools(buildTools())
				.stream(true)
				.build();
	}

	private List<Tool> buildTools() {
		return Arrays.stream(agentium.core.tool.Tool.values()).map(this::buildTool).toList();
	}

	private Tool buildTool(ITool source) {
		return new Tool("function", new Function(source.getName(), source.getDescription(),
				new Parameters(source.getParameters(), source.getRequiredParameters())));
	}

	// "context :[PROJET:" + eclipseContext.getProject() + "]" + " [FICHIER:" +
	// eclipseContext.getFile() + "]"
	private Message buildUserMessage(String userMessage) {
		List<Content> messages = new ArrayList<Content>();
		IProject project = Display.getDefault().syncCall(() -> reitreiveProject());
		if (project != null) {
			messages.add(new TextContent("context:[PROJECT:" + project.getName() + "]"));
		}
		messages.add(new TextContent(userMessage));
		return new Message("user", messages, null);
	}

	private IProject reitreiveProject() {
		IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();

		IProject project = null;
		ISelectionService selectionService = window.getSelectionService();
		if (selectionService != null) {
			ISelection selection = selectionService.getSelection();
			project = extractProject(selection);
		}
		if (project == null) {
			IWorkbenchPage page = window.getActivePage();
			if (page != null) {
				IEditorPart editor = page.getActiveEditor();
				if (editor != null) {
					IEditorInput input = editor.getEditorInput();
					project = Adapters.adapt(input, IProject.class);
					if (project == null) {
						IResource resource = Adapters.adapt(input, IResource.class);
						project = resource.getProject();
					}
				}
			}
		}
		return project;
	}

	private IProject extractProject(ISelection selection) {
		if (!(selection instanceof IStructuredSelection)) {
			return null;
		}
		Object firstElement = ((IStructuredSelection) selection).getFirstElement();
		if (firstElement == null) {
			return null;
		}

		IProject project = Adapters.adapt(firstElement, IProject.class);
		if (project != null) {
			return project;
		}

		IResource resource = Adapters.adapt(firstElement, IResource.class);
		if (resource != null) {
			return resource.getProject();
		}

		return null;
	}
}
