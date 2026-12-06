package agentium.core.client.stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;

import agentium.core.model.response.sse.Sse;

/**
 * Tests unitaires pour la désérialisation stricte des événements SSE OpenAI.
 */
public class SseTest {

	private static final Gson GSON_STRICT = new GsonBuilder()
		.setStrictness(com.google.gson.Strictness.STRICT)
		.create();

	@Test
	public void testDeserializationStandardChunk() {
		String json = """
			{
				"id": "resp-123",
				"choices": [{
					"delta": {
						"content": "Hello",
						"reasoning_content": "Bonjour en français"
					},
					"finish_reason": null
				}]
			}
			""";

		Sse sse = GSON_STRICT.fromJson(json, Sse.class);

		assertNotNull(sse);
		assertEquals("resp-123", sse.getId());
		assertEquals(1, sse.getChoices().size());

		Sse.Choice choice = sse.getChoices().get(0);
		assertNotNull(choice.getDelta());
		assertEquals("Hello", choice.getDelta().getContent());
		assertEquals("Bonjour en français", choice.getDelta().getReasoningContent());
		assertNull(choice.getFinishReason());
	}

	@Test
	public void testDeserializationReasoningOnly() {
		String json = """
			{
				"id": "resp-456",
				"choices": [{
					"delta": {
						"reasoning_content": "Le problème demande de..."
					},
					"finish_reason": null
				}]
			}
			""";

		Sse sse = GSON_STRICT.fromJson(json, Sse.class);

		assertNotNull(sse);
		assertEquals(1, sse.getChoices().size());

		Sse.Choice choice = sse.getChoices().get(0);
		assertNull(choice.getDelta().getContent());
		assertEquals("Le problème demande de...", choice.getDelta().getReasoningContent());
	}

	@Test
	public void testDeserializationCompletion() {
		String json = """
			{
				"id": "resp-789",
				"choices": [{
					"delta": {
						"content": "réponse finale"
					},
					"finish_reason": "stop"
				}]
			}
			""";

		Sse sse = GSON_STRICT.fromJson(json, Sse.class);

		assertNotNull(sse);
		assertEquals("stop", sse.getChoices().get(0).getFinishReason());
	}

	@Test
	public void testDeserializationInvalidJsonSyntax() {
		// JSON invalide : manquant une accolade fermante
		assertThrows(JsonSyntaxException.class, () -> {
			GSON_STRICT.fromJson("{invalid json", Sse.class);
		});
	}

	@Test
	public void testSerializationRoundTrip() {
		Sse original = new Sse();
		original.setId("resp-test");
		Sse.Choice choice = new Sse.Choice();
		Sse.Choice.Delta delta = new Sse.Choice.Delta();
		delta.setContent("Test content");
		delta.setReasoningContent("Test reasoning");
		choice.setDelta(delta);
		choice.setFinishReason("stop");
		original.setChoices(java.util.List.of(choice));
//		original.setFinishReason("stop");

		String json = GSON_STRICT.toJson(original);
		Sse deserialized = GSON_STRICT.fromJson(json, Sse.class);

		assertEquals("resp-test", deserialized.getId());
		assertEquals(1, deserialized.getChoices().size());
		assertEquals("Test content", deserialized.getChoices().get(0).getDelta().getContent());
		assertEquals("Test reasoning", deserialized.getChoices().get(0).getDelta().getReasoningContent());
		assertEquals("stop", deserialized.getChoices().get(0).getFinishReason());
	}

	@Test
	public void testDeserializationWithUnknownFieldIgnored() {
		// Gson ignore les champs inconnus par défaut
		String json = """
			{
				"id": "resp-123",
				"choices": [{
					"delta": {
						"content": "Hello",
						"unknown_field": "ignored"
					},
					"extra": "also ignored"
				}]
			}
			""";

		Sse sse = GSON_STRICT.fromJson(json, Sse.class);

		assertNotNull(sse);
		assertEquals("resp-123", sse.getId());
		assertEquals(1, sse.getChoices().size());

		Sse.Choice choice = sse.getChoices().get(0);
		assertNotNull(choice.getDelta());
		assertEquals("Hello", choice.getDelta().getContent());
		assertNull(choice.getDelta().getReasoningContent());
	}

}
