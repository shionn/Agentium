package agentium.core.context;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.runtime.Adapters;
import org.eclipse.e4.core.di.annotations.Creatable;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.ISelectionListener;
import org.eclipse.ui.ISelectionService;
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

	public void bind() {
		Display.getDefault().asyncExec(() ->{
			IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
			ISelectionService selectionService = window.getSelectionService();
			selectionService.addSelectionListener(this);
			
		});
	}

	@Override
	public void selectionChanged(IWorkbenchPart arg0, ISelection selection) {
		Object firstElement = ((IStructuredSelection) selection).getFirstElement();
		if (firstElement != null) {
			IProject project = Adapters.adapt(firstElement, IProject.class);
			System.out.println(project);
			IResource resource = Adapters.adapt(firstElement, IResource.class);
			if (resource != null) {
				System.out.println(resource.getProject());
			}
		}

	}

}
