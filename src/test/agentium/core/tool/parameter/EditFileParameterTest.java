package agentium.core.tool.parameter;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import agentium.core.tool.Tool;
import agentium.core.tool.ToolExecutionException;

/**
 * Vérifie que les messages d'erreur des paramètres sont auto-porteurs :
 * ils nomment le paramètre fautif, listent les clés attendues (récursivement)
 * et les clés reçues, pour que le LLM puisse réémettre sans aller-retour.
 */
public class EditFileParameterTest {

	@Test
	public void testMissingOldTextInEditItem() {
		Map<String, Object> edit = new HashMap<>();
		edit.put("searchText", "contenu à trouver");
		edit.put("newText", "contenu de remplacement");
		Map<String, Object> parameters = new HashMap<>();
		parameters.put("filePath", "/Agentium/src/test.txt");
		parameters.put("edits", List.of(edit));

		ParameterReader reader = new ParameterReader(Tool.EditFile, parameters);

		ToolExecutionException exception = assertThrows(ToolExecutionException.class,
				() -> reader.readEdits());

		String message = exception.getMessage();
		assertTrue(message.contains("missing required parameter `oldText`"), message);
		assertTrue(message.contains("edits[{oldText, newText}]"), message);
		assertTrue(message.contains("edits[{searchText, newText}]"), message);
	}

	@Test
	public void testOldTextPresentButEmpty() {
		Map<String, Object> edit = new HashMap<>();
		edit.put("oldText", "");
		edit.put("newText", "contenu de remplacement");
		Map<String, Object> parameters = new HashMap<>();
		parameters.put("filePath", "/Agentium/src/test.txt");
		parameters.put("edits", List.of(edit));

		ParameterReader reader = new ParameterReader(Tool.EditFile, parameters);

		ToolExecutionException exception = assertThrows(ToolExecutionException.class,
				() -> reader.readEdits());

		String message = exception.getMessage();
		assertTrue(message.contains("parameter `oldText` is present but empty"), message);
		assertTrue(message.contains("Provide a non-empty value for `oldText`"), message);
	}

	@Test
	public void testWrongNamesInEditItem() {
		Map<String, Object> edit = new HashMap<>();
		edit.put("searchText", "contenu à trouver");
		edit.put("replaceText", "contenu de remplacement");
		Map<String, Object> parameters = new HashMap<>();
		parameters.put("filePath", "/Agentium/src/test.txt");
		parameters.put("edits", List.of(edit));

		ParameterReader reader = new ParameterReader(Tool.EditFile, parameters);

		ToolExecutionException exception = assertThrows(ToolExecutionException.class,
				() -> reader.readEdits());

		String message = exception.getMessage();
		assertTrue(message.contains("missing required parameter `oldText`"), message);
		assertTrue(message.contains("edits[{oldText, newText}]"), message);
		assertTrue(message.contains("edits[{searchText, replaceText}]"), message);
	}

}
