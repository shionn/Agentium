package agentium.core.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.google.gson.Gson;

import agentium.core.model.request.Content;
import agentium.core.model.request.Message;
import agentium.core.model.request.Request;
import agentium.core.model.request.Tool;

/** Tests unitaires Request (T1..T6, T7). */
class RequestTest {

	private final Gson gson = new Gson();

	// T1
	@Test
	void testRequestSerializesToOpenAIBody() {
		Request req = Request
				.builder()
				.model("gpt-4o")
				.messages(java.util.List
						.of(new Message("system", Content.builder().text("Tu es assistant").build()),
								new Message("user", Content.builder().text("Bonjour").build())))
				.temperature(0.8)
				.stream(true)
				.maxTokens(256)
				.topP(0.9)
				.stop(java.util.List.of("STOP", "FIN"))
				.build();

		String json = gson.toJson(req).trim();
		assertEquals(
				"{\"model\":\"gpt-4o\",\"messages\":[{\"role\":\"system\",\"content\":[{\"type\":\"text\",\"text\":\"Tu es assistant\"}]},{\"role\":\"user\",\"content\":[{\"type\":\"text\",\"text\":\"Bonjour\"}]}],\"temperature\":0.8,\"stream\":true,\"max_tokens\":256,\"top_p\":0.9,\"stop\":[\"STOP\",\"FIN\"]}",
				json);
	}

	// T3
	@Test
	void testBuildMaxTokensZeroMeansUnlimited() {
		Request req1 = Request
				.builder()
				.model("gpt-4o")
				.messages(java.util.List.of(new Message("user", Content.builder().text("Test").build())))
				.maxTokens(0)
				.build();
		String json1 = gson.toJson(req1);
		assertTrue(json1.contains("\"max_tokens\":0"));

		Request req2 = Request
				.builder()
				.model("gpt-4o")
				.messages(java.util.List.of(new Message("user", Content.builder().text("Test").build())))
				.maxTokens(null)
				.build();
		String json2 = gson.toJson(req2);
		assertFalse(json2.contains("\"max_tokens\""));
	}

	// T4
	@Test
	void testStreamTrueByDefaultWhenNotSet() {
		Request req = Request
				.builder()
				.model("gpt-4o")
				.messages(java.util.List.of(new Message("user", Content.builder().text("Test").build())))
				.build();

		String json = gson.toJson(req);
		assertTrue(json.contains("\"stream\":true"));
	}

	// T4b
	@Test
	void testStreamFalseWhenExplicitlySetToFalse() {
		Request req = Request
				.builder()
				.model("gpt-4o")
				.messages(java.util.List.of(new Message("user", Content.builder().text("Test").build())))
				.stream(false)
				.build();

		String json = gson.toJson(req);
		assertFalse(json.contains("\"stream\":true"));
	}

	// T5
	@Test
	void testBuildThrowsOnEmptyMessages() {
		assertThrows(IllegalStateException.class,
				() -> Request.builder().model("gpt-4o").messages(java.util.List.of()).build());
		assertThrows(IllegalStateException.class, () -> Request.builder().model("gpt-4o").messages(null).build());
	}

	// T6
	@Test
	void testMessageSerializesRoleAndContent() {
		Message msg = new Message("system", Content.builder().text("Initialisation").build());
		String json = gson.toJson(msg);
		assertEquals("{\"role\":\"system\",\"content\":[{\"type\":\"text\",\"text\":\"Initialisation\"}]}", json);
	}

	// T7a
	@Test
	void testToolsSerializeWithFunctionMetadata() {
		Request req = Request
				.builder()
				.model("gpt-4o")
				.messages(java.util.List.of(new Message("user", Content.builder().text("Test").build())))
				.tools(java.util.List
						.of(new Tool("function",
								new Tool.Function("readFile", "Lit un fichier",
										new Tool.Function.Parameters(
												java.util.Map.of("type", Tool.Function.Parameters.Parameter.builder().type("object").build()),
												null)))))
				.build();

		String json = gson.toJson(req).trim();
		assertTrue(json.contains("\"model\":\"gpt-4o\""));
		assertTrue(json.contains("\"stream\":true"));
		assertTrue(json.contains("\"name\":\"readFile\""));
		assertTrue(json.contains("\"description\":\"Lit un fichier\""));
		assertTrue(json.contains("\"type\":\"object\""));
	}

	// T7b
	@Test
	void testToolsOmittedWhenNull() {
		Request req = Request
				.builder()
				.model("gpt-4o")
				.messages(java.util.List.of(new Message("user", Content.builder().text("Test").build())))
				.build();

		String json = gson.toJson(req).trim();
		assertFalse(json.contains("\"tools\""));
	}

	// T7c
	@Test
	void testBuilderStoresToolsAndBuildAssignsField() {
		java.util.List<Tool> tools = java.util.List
				.of(new Tool("function", new Tool.Function("test", "Test tool",
						new Tool.Function.Parameters(
								java.util.Map.of("x", Tool.Function.Parameters.Parameter.builder().type("string").build()),
								null))));
		Request req = Request
				.builder()
				.model("gpt-4o")
				.messages(java.util.List.of(new Message("user", Content.builder().text("Test").build())))
				.tools(tools)
				.build();

		assertEquals(tools, req.getTools());
	}
}
