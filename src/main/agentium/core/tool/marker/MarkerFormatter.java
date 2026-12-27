package agentium.core.tool.marker;

import java.util.List;

import org.eclipse.core.resources.IMarker;

public class MarkerFormatter {

	public String format(List<IMarker> problems, int limit) {
		StringBuilder response = new StringBuilder();
		problems.stream().limit(limit).forEach(marker -> {
			response
					.append('[')
					.append(mapSeverity(marker))
					.append("] ")
					.append(marker.getResource().getFullPath().toString())
					.append(':');
			int line = marker.getAttribute(IMarker.LINE_NUMBER, -1);
			if (line != -1) {
				response.append(line);
			}
			response.append(" - ").append(marker.getAttribute(IMarker.MESSAGE, "unknown problem")).append('\n');
		});
		if (limit < problems.size()) {
			response.append(problems.size() - limit).append(" more problems not shown");
		}
		return response.toString();
	}

	private String mapSeverity(IMarker marker) {
		int severity = marker.getAttribute(IMarker.SEVERITY, IMarker.SEVERITY_ERROR);
		return switch (severity) {
		case IMarker.SEVERITY_ERROR -> "ERROR";
		case IMarker.SEVERITY_WARNING -> "WARNING";
		case IMarker.SEVERITY_INFO -> "INFO";
		default -> "UNKNOWN";
		};
	}

}
