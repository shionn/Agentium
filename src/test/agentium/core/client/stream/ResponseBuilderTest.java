package agentium.core.client.stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Tests unitaires de l'agrégation SSE en liste de réponses concaténées. Tous non liés à un UC existant.
 */
public class ResponseBuilderTest {

	@Test
	public void testOnSseContentChunk() {
		Sse sse = new Sse();
		sse.setChoices(List.of(newChoice("Bonjour", null, null)));

		ResponseBuilder builder = new ResponseBuilder();
		builder.onSse(sse);

		List<Response> responses = builder.getResponses();
		assertEquals(1, responses.size());
		Response response = responses.get(0);
		assertEquals(Response.Type.CONTENT, response.getType());
		assertEquals("Bonjour", response.getContent());
		assertNull(response.getReasoningContent());
		assertNull(response.getToolCall());
	}

	@Test
	public void testOnSseConcatenatesContentChunks() {
		Sse sse = new Sse();
		sse.setChoices(List.of(newChoice("Hello", null, null))); // chunk 1: content "Hello"
		ResponseBuilder builder = new ResponseBuilder();
		builder.onSse(sse);

		sse = new Sse(); // chunk 2: content "World" sur un evenement neuf (même type) -> concatene
		sse.setChoices(List.of(newChoice("World", null, null)));
		builder.onSse(sse);

		List<Response> responses = builder.getResponses();
		assertEquals(1, responses.size()); // 2 chunks content -> une seule Response CONTENT
		assertTypeAndContent(responses.get(0), Response.Type.CONTENT, "HelloWorld");
	}

	@Test
	public void testOnSseReasoningChunk() {
		Sse sse = new Sse();
		sse.setChoices(List.of(newChoice(null, "Réfléchis", null)));

		ResponseBuilder builder = new ResponseBuilder();
		builder.onSse(sse);

		List<Response> responses = builder.getResponses();
		assertEquals(1, responses.size());
		Response response = responses.get(0);
		assertEquals(Response.Type.REASONING, response.getType());
		assertEquals("Réfléchis", response.getReasoningContent());
		assertNull(response.getContent());
	}

	@Test
	public void testOnSseToolCallChunk() {
		Sse.Choice.Delta.ToolCall toolCall = new Sse.Choice.Delta.ToolCall();
		toolCall.setId("call_1");
		toolCall.setType("function");
		Sse.Choice.Delta.ToolCall.Function function = new Sse.Choice.Delta.ToolCall.Function();
		function.setName("readFile");
		function.setArguments("{\"p\":\"x\"}");
		toolCall.setFunction(function);
		Sse sse = new Sse();
		sse.setChoices(List.of(newChoice(null, null, toolCall)));

		ResponseBuilder builder = new ResponseBuilder();
		builder.onSse(sse);

		List<Response> responses = builder.getResponses();
		assertEquals(1, responses.size());
		Response response = responses.get(0);
		assertEquals(Response.Type.TOOL_CALL, response.getType());
		assertNotNull(response.getToolCall());
		assertSame(toolCall, response.getToolCall()); // réutilisation directe de la sous-forme Sse (pas de copie)
		assertEquals("call_1", response.getToolCall().getId());
		assertEquals("function", response.getToolCall().getType());
		assertEquals("readFile", response.getToolCall().getFunction().getName());
		assertEquals("{\"p\":\"x\"}", response.getToolCall().getFunction().getArguments());
	}

	@Test
	public void testOnSseIgnoresEmptyDelta() {
		Sse sse = new Sse();
		sse.setChoices(List.of(newChoice(null, null, null))); // content, reasoning_content et tool_calls tous absents

		ResponseBuilder builder = new ResponseBuilder();
		builder.onSse(sse);

		assertEquals(0, builder.getResponses().size());
	}

	@Test
	public void testOnSseSingleChoiceOnlyInPractice() {
		Sse sse = new Sse();
		sse.setChoices(List.of(newChoice("A", null, null)));

		ResponseBuilder builder = new ResponseBuilder();
		builder.onSse(sse);

		assertEquals(1, builder.getResponses().size());
	}

	@Test
	public void testOnSseAccumulatesMixedResponses() {
		Sse sse = new Sse();
		sse.setChoices(List.of(newChoice("A", null, null))); // chunk 1: content only
		ResponseBuilder builder = new ResponseBuilder();
		builder.onSse(sse);

		sse = new Sse(); // chunk 2: reasoning only (fresh event)
		Sse.Choice choice = new Sse.Choice();
		Sse.Choice.Delta delta = new Sse.Choice.Delta();
		delta.setReasoningContent("R");
		choice.setDelta(delta);
		sse.setChoices(List.of(choice));
		builder.onSse(sse);

		List<Response> responses = builder.getResponses();
		assertEquals(2, responses.size()); // content A + reasoning R (toolcall absent -> pas d'erreur)
		assertTypeAndContent(responses.get(0), Response.Type.CONTENT, "A");
		assertTypeAndContent(responses.get(1), Response.Type.REASONING, "R");
	}

	@Test
	public void testOnSseAppendsNewResponseWhenTypeChanges() {
		Sse sse = new Sse();
		sse.setChoices(List.of(newChoice("A", null, null))); // event 1: content type
		ResponseBuilder builder = new ResponseBuilder();
		builder.onSse(sse);

		sse = new Sse(); // event 2: reasoning type (fresh event) -> new Response appended
		Sse.Choice choice = new Sse.Choice();
		Sse.Choice.Delta delta = new Sse.Choice.Delta();
		delta.setReasoningContent("R");
		choice.setDelta(delta);
		sse.setChoices(List.of(choice));
		builder.onSse(sse);

		List<Response> responses = builder.getResponses();
		assertEquals(2, responses.size()); // l'élément précédent n'est pas remplacé : nouvelle Response ajoutée
	}

	@Test
	public void testOnSseSkipsEmptyChunks() {
		Sse sse = new Sse();
		sse.setChoices(List.of(newChoice("A", null, null))); // chunk 1: content A
		ResponseBuilder builder = new ResponseBuilder();
		builder.onSse(sse);

		Sse emptyChunk = new Sse(); // chunk 2: delta vide (aucun champ renseigné) -> rien ajouté
		emptyChunk.setChoices(List.of(newChoice(null, null, null)));
		builder.onSse(emptyChunk);

		sse = new Sse(); // chunk 3: content B sur un evenement neuf
		sse.setChoices(List.of(newChoice("B", null, null)));
		builder.onSse(sse);

		List<Response> responses = builder.getResponses();
		assertEquals(2, responses.size()); // le chunk vide n'ajoute rien ; l'ordre A puis B est préservé
		assertTypeAndContent(responses.get(0), Response.Type.CONTENT, "A");
		assertTypeAndContent(responses.get(1), Response.Type.CONTENT, "B");
	}

	private void assertTypeAndContent(Response response, Response.Type type, String content) {
		assertEquals(type, response.getType());
		if (type == Response.Type.REASONING) assertEquals(content, response.getReasoningContent());
		else if (type == Response.Type.CONTENT) assertEquals(content, response.getContent());
	}

	private Sse.Choice newChoice(String content, String reasoningContent, Sse.Choice.Delta.ToolCall toolCall) {
		Sse.Choice choice = new Sse.Choice();
		Sse.Choice.Delta delta = new Sse.Choice.Delta();
		if (content != null) delta.setContent(content);
		if (reasoningContent != null) delta.setReasoningContent(reasoningContent);
		delta.setToolCalls(toolCall == null ? null : List.of(toolCall)); // tool_calls nul si aucun outil (evite NPE appendToolCalls sur liste vide)
		choice.setDelta(delta);
		return choice;
	}

	private Sse.Choice.Delta.ToolCall toolCall(String id, String type, String name, String arguments) {
		Sse.Choice.Delta.ToolCall call = new Sse.Choice.Delta.ToolCall();
		call.setId(id);
		call.setType(type);
		Sse.Choice.Delta.ToolCall.Function function = new Sse.Choice.Delta.ToolCall.Function();
		function.setName(name);
		function.setArguments(arguments);
		call.setFunction(function);
		return call;
	}
}
