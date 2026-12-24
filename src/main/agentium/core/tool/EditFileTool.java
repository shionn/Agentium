package agentium.core.tool;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IFile;

import agentium.core.mode.Mode;
import agentium.core.model.request.Tool.Function.Parameters.Parameter;
import agentium.core.tool.file.FileReader;
import agentium.core.tool.file.FileWriter;
import agentium.core.tool.parameter.ParameterReader;
import agentium.core.tool.parameter.SearchReplace;

public class EditFileTool implements ITool {


	private static final String DESCRIPTION = """
Edit an existing file in the workspace using exact SEARCH/REPLACE blocks.
Each edit contains a SEARCH block that must match the exact content of the file,
and a REPLACE block with the new content.
The comparison normalizes line endings and leading/trailing whitespace per line,
but the indentation and the relative order of the non-whitespace content must match exactly.
Rules:
(1) Read the file before editing it and copy the SEARCH block verbatim from the file content,
including surrounding lines if needed to make it unique.
(2) The SEARCH block must match exactly once in the file.
If it is not found, or if it matches multiple times, the edit is rejected and an error is
returned: in that case, re-read the file and retry with more surrounding context.
(3) Group all edits for the same file in a single call.
(4) Never overlap edits. A SEARCH block must not be empty; to delete content,
put the content to delete in SEARCH and leave REPLACE empty.
Use this tool for modifying existing files. Use WriteFile to create new files.""";

	private static final String FILE_PATH_DESCRIPTION = "workspace-relative path (ex: /Project/subfolder/filename.ext). The file must already exist; use the file creation tool `WriteFile` to create new files.";

	private static final String EDIT_DESCRIPTION = "List of edits to apply, in order. All edits target the same file. Edits must not overlap.";

	private static final String SEARCH_DESCRIPTION = """
The exact content to find in the file. Copy it verbatim from the file content.
Line endings and indentation are normalized for matching, but the content and
order of lines must match exactly.
Include enough surrounding lines so that this block appears exactly once in the file.
Must not be empty.""";


	private static final String REPLACE_DESCRIPTION = """
The content that replaces the SEARCH block, with the same indentation style as the surrounding code.
May be empty to delete the matched content. When only part of the file changes, you may repeat
unchanged lines between two SEARCH/REPLACE pairs to keep them in context, but never repeat the
same lines inside both search and replace of a single edit.""";

	private static final String OVERLAPPING_EXCEPTION = """
Overlapping edits detected.
Edit #%d (search starts with: "%s") overlaps with edit #%d (search starts with: "%s").
Merge these two edits into a single one covering the whole region, then retry.""";

	
	@Override
	public String doTooling(Map<String, Object> parameters) throws Exception {
		IFile file = new ParameterReader(parameters).readFilePath();
		String[] filelines = new FileReader().read(file).split("\n", -1);
		List<SearchReplace> searchReplaces = new ParameterReader(parameters).readEdits();
		for (SearchReplace searchReplace : searchReplaces) {
			findUniqueMatch(filelines, searchReplace);
		}
		searchReplaces = sortMatch(searchReplaces);
		checkOverlaps(searchReplaces);
		List<String> lines = new ArrayList<>(Arrays.asList(filelines));

		StringBuilder response = new StringBuilder();
		for (SearchReplace searchReplace : searchReplaces.reversed()) {

			lines = applyOne(lines, searchReplace, response);
		}
		String content = toContent(lines);
		new FileWriter().write(file, content);
		return response.toString();
	}

	private void findUniqueMatch(String[] filelines, SearchReplace searchReplace) {
		String[] searchlines = searchReplace.getSearchLines();
		int matchStart = -1;
		for (int start = 0; start <= filelines.length - searchlines.length; start++) {
			if (matchesAt(filelines, start, searchlines)) {
				if (matchStart != -1) {
					throw new IllegalArgumentException("Search block matches multiple times. "
							+ "Add more surrounding context lines to make it unique.");
				}
				matchStart = start;
			}
		}
		if (matchStart == -1) {
			throw new IllegalArgumentException(
					"Search block not found. " + "Re-read the file and retry with content copied verbatim from it.");
		}
		searchReplace.setStartSearchMatch(matchStart);
	}

	private boolean matchesAt(String[] filelines, int start, String[] searchlines) {
		for (int line = 0; line < searchlines.length; line++) {
			if (!filelines[start + line].strip().equals(searchlines[line].strip())) {
				return false;
			}
		}
		return true;
	}

	private List<SearchReplace> sortMatch(List<SearchReplace> searchReplaces) {
		return searchReplaces
				.stream()
				.sorted((a, b) -> Integer.compare(a.getStartSearchMatch(), b.getStartSearchMatch()))
				.toList();
	}

	private void checkOverlaps(List<SearchReplace> searchReplaces) {
		for (int i = 1; i < searchReplaces.size(); i++) {
			SearchReplace previous = searchReplaces.get(i - 1);
			SearchReplace current = searchReplaces.get(i);
			if (current.getStartSearchMatch() < previous.getEndSearchMatch()) {
				throw new IllegalArgumentException(OVERLAPPING_EXCEPTION
						.formatted(current.getStartSearchMatch() + 1, current.getSearchLines()[0],
								previous.getStartSearchMatch() + 1, previous.getSearchLines()[0]));

			}
		}
	}

	private List<String> applyOne(List<String> lines, SearchReplace searchReplace, StringBuilder response) {

		List<String> before = lines.subList(0, searchReplace.getStartSearchMatch());
		List<String> replace = lines.subList(searchReplace.getStartSearchMatch(), searchReplace.getEndSearchMatch());
		List<String> after = lines.subList(searchReplace.getEndSearchMatch(), lines.size());
		lines = new ArrayList<>(before);
		lines.addAll(Arrays.asList(searchReplace.getReplaceLines()));
		lines.addAll(after);

		response.append("Edit (line ").append(searchReplace.getStartSearchMatch() + 1).append("):").append('\n');
		replace.forEach(line -> response.append('-').append(line).append('\n'));
		Arrays.stream(searchReplace.getReplaceLines()).forEach(line -> response.append('+').append(line).append('\n'));
		return lines;
	}

	private String toContent(List<String> lines) {
		StringBuilder content = new StringBuilder();
		lines.stream().forEach(line -> {
			content.append(line).append('\n');
		});
		return content.toString();
	}

	@Override
	public String getDescription() {
		return DESCRIPTION;
	}

	@Override
	public Map<String, Parameter> getParameters() {
		Map<String, Parameter> parameters = new HashMap<String, Parameter>();
		parameters.put("filePath", Parameter.builder().string().description(FILE_PATH_DESCRIPTION).build());
		parameters.put("edits", Parameter
				.builder()
				.array()
				.description(EDIT_DESCRIPTION)
				.items(Parameter
						.builder()
						.object()
						.required("search", "replace")
						.properties("search", Parameter.builder().string().description(SEARCH_DESCRIPTION).build())
						.properties("replace", Parameter.builder().string().description(REPLACE_DESCRIPTION).build())
						.build())
				.build());
		return parameters;
	}

	@Override
	public List<String> getRequiredParameters() {
		return Arrays.asList("filePath", "edits");
	}

	@Override
	public List<Mode> getModes() {
		return Arrays.asList(Mode.Agent);
	}

}
