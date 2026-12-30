package agentium.core.tool;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import agentium.core.mode.Mode;
import agentium.core.model.request.Tool.Function.Parameters.Parameter;

public enum Tool implements ITool {
	AskUser(new AskUserTool()),
	BuildProject(new BuildProjectTool()),
	// CopyFile
	DeleteFile(new DeleteFileTool()),
	EditFile(new EditFileTool()),
	// FindJavaType //2
	FindReferences(new FindReferencesTool()),
	// FindResource //2
	GrepFiles(new GrepFileTool()),
	ListProject(new ListProjectTool()),
	MoveFile(new MoveFileTool()),
	ReadFile(new ReadFileTool()),
	ReadProjectProblems(new ReadProjectProblemsTool()),
	// ReplaceLines()
	RefreshProject(new RefreshProjectTool()),
	RunTests(new RunTestsTool()),
	SearchFiles(new SearchFilesTool()),
	// TypeHierarchy()
	// SearchWeb(),
	WriteFile(new WriteFileTool()),
	WritePlan(new WritePlanTool())
	;

	private ITool tool;

	Tool(ITool tool) {
		this.tool = tool;
	}

	public static ITool fromName(String name) {
		return Arrays
				.stream(values())
				.filter(t -> t.getName().equals(name))
				.findAny()
				.orElseThrow(() -> new IllegalArgumentException("Unknown tool: " + name));
	}

	@Override
	public String doTooling(Map<String, Object> parameters) throws Exception {
		return tool.doTooling(parameters);
	}

	@Override
	public String getName() {
		return tool.getName();
	}

	@Override
	public String getDescription() {
		return tool.getDescription();
	}

	@Override
	public Map<String, Parameter> getParameters() {
		return tool.getParameters();
	}

	@Override
	public List<String> getRequiredParameters() {
		return tool.getRequiredParameters();
	}
	
	@Override
	public List<Mode> getModes() {
		return tool.getModes();
	}
	

}
