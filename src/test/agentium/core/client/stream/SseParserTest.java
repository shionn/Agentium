package agentium.core.client.stream;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;

import org.junit.jupiter.api.Test;

public class SseParserTest {

	private final SseParser parser = new SseParser();

	@Test
	public void testParse_jsonDataWithChoices() {
		String json = "data: {\"choices\":[{\"delta\":{\"reasoning_content\":\"raisonnement\",\"content\":\"réponse\"}}]}";
		StreamingEvent result = parser.parse(json);
		assertEquals("message", result.getType());
		Object choicesObj = result.getData().get("choices");
		assertNotNull(choicesObj);
		java.util.List<?> choicesList = (java.util.List<?>) choicesObj;
		Map<?, ?> firstChoice = (Map<?, ?>) choicesList.get(0);
		Map<?, ?> delta = (Map<?, ?>) firstChoice.get("delta");
		assertEquals("raisonnement", delta.get("reasoning_content"));
		assertEquals("réponse", delta.get("content"));
	}

	@Test
	public void testParse_jsonDataWithReasoningOnly() {
		String json = "data: {\"choices\":[{\"delta\":{\"reasoning_content\":\"raisonnement\"}}]}";
		StreamingEvent result = parser.parse(json);
		assertEquals("message", result.getType());
		Object choicesObj = result.getData().get("choices");
		assertNotNull(choicesObj);
		java.util.List<?> choicesList = (java.util.List<?>) choicesObj;
		Map<?, ?> firstChoice = (Map<?, ?>) choicesList.get(0);
		Map<?, ?> delta = (Map<?, ?>) firstChoice.get("delta");
		assertEquals("raisonnement", delta.get("reasoning_content"));
		assertNull(delta.get("content"));
	}

	@Test
	public void testParse_jsonDataWithContentOnly() {
		String json = "data: {\"choices\":[{\"delta\":{\"content\":\"réponse\"}}]}";
		StreamingEvent result = parser.parse(json);
		assertEquals("message", result.getType());
		Object choicesObj = result.getData().get("choices");
		assertNotNull(choicesObj);
		java.util.List<?> choicesList = (java.util.List<?>) choicesObj;
		Map<?, ?> firstChoice = (Map<?, ?>) choicesList.get(0);
		Map<?, ?> delta = (Map<?, ?>) firstChoice.get("delta");
		assertNull(delta.get("reasoning_content"));
		assertEquals("réponse", delta.get("content"));
	}

	@Test
	public void testParse_emptyData() {
		String data = "";
		StreamingEvent result = parser.parse(data);
		assertEquals("message", result.getType());
		assertTrue(result.getData().isEmpty());
	}

	@Test
	public void testParse_doneMarker() {
		String data = "[DONE]";
		StreamingEvent result = parser.parse(data);
		assertEquals("message", result.getType());
		assertTrue(result.getData().isEmpty());
		assertFalse(result.isDone());
	}

	@Test
	public void testParse_invalidJsonThrowsIllegalStateException() {
		String data = "data: {invalid json}";
		assertThrows(IllegalStateException.class, () -> parser.parse(data));
	}

	@Test
	public void testParse_contentDelta_reasoningAndContent() {
		Map<String, Object> event = Map.of(
			"type", "message",
			"choices", java.util.List.of(Map.of("delta", Map.of("reasoning_content", "raisonnement", "content", "réponse")))
		);
		StreamingEvent result = StreamingEvent.from(event);
		assertEquals("raisonnementréponse", result.contentDelta());
	}

	@Test
	public void testParse_contentDelta_reasoningOnly() {
		Map<String, Object> event = Map.of(
			"type", "message",
			"choices", java.util.List.of(Map.of("delta", Map.of("reasoning_content", "raisonnement")))
		);
		StreamingEvent result = StreamingEvent.from(event);
		assertEquals("raisonnement", result.contentDelta());
	}

	@Test
	public void testParse_contentDelta_contentOnly() {
		Map<String, Object> event = Map.of(
			"type", "message",
			"choices", java.util.List.of(Map.of("delta", Map.of("content", "réponse")))
		);
		StreamingEvent result = StreamingEvent.from(event);
		assertEquals("réponse", result.contentDelta());
	}

	@Test
	public void testParse_contentDelta_emptyData() {
		Map<String, Object> event = Map.of("type", "message");
		StreamingEvent result = StreamingEvent.from(event);
		assertEquals("", result.contentDelta());
	}

	@Test
	public void testParse_contentDelta_noChoices() {
		Map<String, Object> event = Map.of("type", "message");
		StreamingEvent result = StreamingEvent.from(event);
		assertEquals("", result.contentDelta());
	}

	@Test
	public void testIsDone_true() {
		Map<String, Object> event = Map.of("type", "done");
		StreamingEvent result = StreamingEvent.from(event);
		assertTrue(result.isDone());
	}

	@Test
	public void testIsDone_false() {
		Map<String, Object> event = Map.of("type", "message");
		StreamingEvent result = StreamingEvent.from(event);
		assertFalse(result.isDone());
	}
}
