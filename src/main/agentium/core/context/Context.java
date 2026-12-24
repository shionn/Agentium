package agentium.core.context;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.runtime.Adapters;
import org.eclipse.core.runtime.IPath;
import org.eclipse.e4.core.di.annotations.Creatable;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.ISelectionListener;
import org.eclipse.ui.ISelectionService;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;

@Creatable
public class Context implements ISelectionListener {

	private static class LazyHolder {
		private static final Context instance = new Context();
	}

	public static Context getInstance() {
		return LazyHolder.instance;
	}

	private IProject project = null;
	private IResource resource = null;
	private boolean pinned = false;
	private List<BiConsumer<IProject, Boolean>> projectChangeListeners = new ArrayList<>();
	private List<Consumer<IResource>> resourceChangeListeners = new ArrayList<>();

	public void bind() {
		Display.getDefault().asyncExec(() -> {
			IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
			ISelectionService selectionService = window.getSelectionService();
			selectionService.addSelectionListener(this);
		});
	}

	@Override
	public void selectionChanged(IWorkbenchPart arg0, ISelection selection) {
		if (!pinned) {
			IProject selectedProject = searchSelectedProject(selection);
			IResource selectedResource = searchSelectedRessource();
			if (selectedProject == null && selectedResource != null) {
				selectedProject = selectedResource.getProject();
			}
			if (selectedProject != null && project != selectedProject) {
				project = selectedProject;
				projectChangeListeners.forEach(l -> l.accept(project, pinned));
			}
			if (selectedResource != null && resource != selectedResource) {
				resource = selectedResource;
				resourceChangeListeners.forEach(l -> l.accept(resource));
			}
		}
	}

	private IProject searchSelectedProject(ISelection selection) {
		IStructuredSelection structuredSelection = Adapters.adapt(selection, IStructuredSelection.class);
		if (structuredSelection != null) {
			Object firstElement = structuredSelection.getFirstElement();
			if (firstElement != null) {
				IProject project = Adapters.adapt(firstElement, IProject.class);
				if (project != null) {
					return project;
				}
				IResource resource = Adapters.adapt(firstElement, IResource.class);
				if (resource != null) {
					return resource.getProject();
				}
			}
		}
		return null;
	}

	private IResource searchSelectedRessource() {
		IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
		IWorkbenchPage page = window.getActivePage();
		if (page != null) {
			IEditorPart editor = page.getActiveEditor();
			if (editor != null) {
				IEditorInput input = editor.getEditorInput();
				IResource resource = Adapters.adapt(input, IResource.class);
				return resource;
			}
		}
		return null;
	}

	public String getProjectName() {
		return Optional.ofNullable(project).map(IProject::getName).orElse(null);
	}

	public String getResourcePath() {
		return Optional.ofNullable(resource).map(IResource::getFullPath).map(IPath::toString).orElse(null);
	}

	public void addProjectChangeListener(BiConsumer<IProject, Boolean> listener) {
		this.projectChangeListeners.add(listener);
	}

	public void addResourceChangeListener(Consumer<IResource> listener) {
		this.resourceChangeListeners.add(listener);
	}

	public void togglePin() {
		if (project != null) {
			pinned = !pinned;
			projectChangeListeners.forEach(l -> l.accept(project, pinned));
		}
	}

	public boolean isValued() {
		return project != null;
	}
}
