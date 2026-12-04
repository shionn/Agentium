package agentium.core.chat;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;

import agentium.core.model.Request;

import org.junit.jupiter.api.Test;

/** Tests unitaires Request (T1..T6). */
class RequestTest {

	private final Gson gson = new Gson();

	// T1
	@Test
	void testRequestSerializesToOpenAIBody() {
		Request req = Request.builder()
			.model("gpt-4o")
			.messages(java.util.List.of(new Request.Message("system", "Tu es assistant"), new Request.Message("user", "Bonjour")))
			.temperature(0.8)
			.stream(true)
			.maxTokens(256)
			.topP(0.9)
			.stop(java.util.List.of("STOP", "FIN"))
			.build();

		String json = gson.toJson(req);
		assertEquals("{\"model\":\"gpt-4o\",\"messages\":[{\"role\":\"system\",\"content\":\"Tu es assistant\"},{\"role\":\"user\",\"content\":\"Bonjour\"}],\"temperature\":0.8,\"stream\":true,\"max_tokens\":256,\"top_p\":0.9,\"stop\":[\"STOP\",\"FIN\"]}", json);
	}

	// T2
	@Test
	void testBuildDefaultsTemperatureStreamTopP() {
		Request req = Request.builder()
			.model("gpt-4o")
			.messages(java.util.List.of(new Request.Message("user", "Test")))
			.build();

		String json = gson.toJson(req);
		assertTrue(json.contains("\"temperature\":0.7"));
		assertTrue(json.contains("\"top_p\":1.0"));
		assertTrue(json.contains("\"stream\":true"));
	}

	// T3
	@Test
	void testBuildMaxTokensZeroMeansUnlimited() {
		Request req1 = Request.builder()
			.model("gpt-4o")
			.messages(java.util.List.of(new Request.Message("user", "Test")))
			.maxTokens(0)
			.build();
		String json1 = gson.toJson(req1);
		assertTrue(json1.contains("\"max_tokens\":0"));

		Request req2 = Request.builder()
			.model("gpt-4o")
			.messages(java.util.List.of(new Request.Message("user", "Test")))
			.maxTokens(null)
			.build();
		String json2 = gson.toJson(req2);
		assertTrue(json2.contains("\"max_tokens\":0"));
	}

	// T4
	@Test
	void testStreamTrueByDefaultWhenNotSet() {
		Request req = Request.builder()
			.model("gpt-4o")
			.messages(java.util.List.of(new Request.Message("user", "Test")))
			.build();

		String json = gson.toJson(req);
		assertTrue(json.contains("\"stream\":true"));
	}

	// T5
	@Test
	void testBuildThrowsOnEmptyMessages() {
		assertThrows(IllegalStateException.class, () -> Request.builder()
			.model("gpt-4o")
			.messages(java.util.List.of())
			.build());
		assertThrows(IllegalStateException.class, () -> Request.builder()
			.model("gpt-4o")
			.messages(null)
			.build());
	}

	// T6
	@Test
	void testMessageSerializesRoleAndContent() {
		Request.Message msg = new Request.Message("system", "Initialisation");
		String json = gson.toJson(msg);
		assertEquals("{\"role\":\"system\",\"content\":\"Initialisation\"}", json);
	}
}
