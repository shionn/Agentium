package agentium.core.context;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.runtime.Adapters;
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
	private boolean pinned = false;
	private List<BiConsumer<IProject, Boolean>> listeners = new ArrayList<>();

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
			IProject selected = searchSelectedProject(selection);
			if (selected != null && project != selected) {
				project = selected;
				listeners.forEach(l -> l.accept(project, pinned));
			}
		}
	}

	private IProject searchSelectedProject(ISelection selection) {
		Object firstElement = ((IStructuredSelection) selection).getFirstElement();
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
		return null;
	}

	public String retreiveCurrentFile() {
		return Display.getDefault().syncCall(() -> {
			IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
			String fileName = null;
			IWorkbenchPage page = window.getActivePage();
			if (page != null) {
				IEditorPart editor = page.getActiveEditor();
				if (editor != null) {
					IEditorInput input = editor.getEditorInput();
					IResource resource = Adapters.adapt(input, IResource.class);
					fileName = resource.getFullPath().toString();
				}
			}
			return fileName;
		});
	}

	public String getProjectName() {
		return Optional.ofNullable(project).map(IProject::getName).orElse(null);
	}

	public void addProjectChangeListener(BiConsumer<IProject, Boolean> listener) {
		this.listeners.add(listener);
	}

	public void togglePin() {
		if (project != null) {
			pinned = !pinned;
			listeners.forEach(l -> l.accept(project, pinned));
		}
	}
}
