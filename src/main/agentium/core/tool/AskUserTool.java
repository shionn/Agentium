package agentium.core.tool;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import org.eclipse.jface.dialogs.InputDialog;
import org.eclipse.swt.widgets.Display;

import agentium.core.model.request.Tool.Function.Parameters.Parameter;
import agentium.core.tool.parameter.ParameterReader;

public class AskUserTool implements ITool {
	private static final String DESCRIPTION = "Ask the user a question through a modal dialog and wait for the answer. "
			+ "Use it only when information is required from the user to continue (a decision, a preference, "
			+ "context you cannot find in the codebase). The dialog blocks the user until they answer or cancel.";
	private static final String QUESTION_DESCRIPTION = "the question to ask the user (ex: `Which storage format do you prefer, JSON or XML?`)";

	@Override
	public String doTooling(Map<String, Object> parameters) throws Exception {
		String question = new ParameterReader(Tool.AskUser, parameters).readRequiredValuedStringParam("question");
		AtomicReference<String> answer = new AtomicReference<>();
		Display.getDefault().syncExec(() -> {
			InputDialog dialog = new InputDialog(Display.getDefault().getActiveShell(), "Agentium", question, "",
					value -> value.isBlank() ? "Vide !" : null);
			if (dialog.open() == InputDialog.OK) {
				answer.set(dialog.getValue());
			}
		});
		return answer.get() == null ? "(user closed the dialog without answering)" : answer.get();
	}

	@Override
	public String getDescription() {
		return DESCRIPTION;
	}

	@Override
	public Map<String, Parameter> getParameters() {
		Map<String, Parameter> parameters = new HashMap<>();
		parameters.put("question", Parameter.builder().string().description(QUESTION_DESCRIPTION).build());
		return parameters;
	}

	@Override
	public List<String> getRequiredParameters() {
		return Arrays.asList("question");
	}
//
//	@Override
//	public List<Mode> getModes() {
//		return Arrays.asList(Mode.Ask, Mode.Plan);
//	}

}
