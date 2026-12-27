package agentium.core.tool.marker;

import java.util.Arrays;
import java.util.List;

import org.eclipse.core.resources.IMarker;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.runtime.CoreException;

public class MarkerReader {

	public List<IMarker> findProblems(IResource scope) throws CoreException {
		return Arrays.stream(scope.findMarkers(IMarker.PROBLEM, true, IResource.DEPTH_INFINITE)).sorted((a, b) -> {
			int compare = Integer
					.compare(b.getAttribute(IMarker.SEVERITY, IMarker.SEVERITY_ERROR),
							a.getAttribute(IMarker.SEVERITY, IMarker.SEVERITY_ERROR));
			if (compare == 0) {
				compare = a.getAttribute(IMarker.LOCATION, "/").compareTo(b.getAttribute(IMarker.LOCATION, "/"));
			}
			if (compare == 0) {
				compare = Integer
						.compare(a.getAttribute(IMarker.LINE_NUMBER, -1), b.getAttribute(IMarker.LINE_NUMBER, -1));
			}
			if (compare == 0) {
				compare = a.getAttribute(IMarker.MESSAGE, "").compareTo(b.getAttribute(IMarker.MESSAGE, ""));
			}
			return compare;
		}).toList();
	}

}
