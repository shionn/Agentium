package agentium.core.client.stream;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;

import org.junit.jupiter.api.Test;

public class SseParserTest {

	private final SseParser parser = new SseParser();

	@Test
	public void testParse_jsonDataWithChoices() {
		String sseData = "data: {\"choices\":[{\"delta\":{\"reasoning_content\":\"raisonnement\",\"content\":\"réponse\"}}]}\n\n";
		StreamingEvent result = parser.parse(sseData);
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
		String sseData = "data: {\"choices\":[{\"delta\":{\"reasoning_content\":\"raisonnement\"}}]}\n\n";
		StreamingEvent result = parser.parse(sseData);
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
		String sseData = "data: {\"choices\":[{\"delta\":{\"content\":\"réponse\"}}]}\n\n";
		StreamingEvent result = parser.parse(sseData);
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
		String sseData = "data: \n\n";
		StreamingEvent result = parser.parse(sseData);
		assertEquals("done", result.getType());
		assertFalse(result.getData().isEmpty()); // le map contient {"type":"done"}
	}

	@Test
	public void testParse_doneMarker() {
		String sseData = "data: [DONE]\n\n";
		StreamingEvent result = parser.parse(sseData);
		assertEquals("done", result.getType());
		assertFalse(result.getData().isEmpty()); // le map contient {"type":"done"}
		assertTrue(result.isDone());
	}

	@Test
	public void testParse_invalidJsonThrowsIllegalStateException() {
		String sseData = "data: {invalid json}\n\n";
		assertThrows(IllegalStateException.class, () -> parser.parse(sseData));
	}

	@Test
	public void testParse_contentDelta_reasoningAndContent() {
		String sseData = "data: {\"choices\":[{\"delta\":{\"reasoning_content\":\"raisonnement\",\"content\":\"réponse\"}}]}\n\n";
		StreamingEvent result = parser.parse(sseData);
		assertEquals("raisonnementréponse", result.contentDelta());
	}

	@Test
	public void testParse_contentDelta_reasoningOnly() {
		String sseData = "data: {\"choices\":[{\"delta\":{\"reasoning_content\":\"raisonnement\"}}]}\n\n";
		StreamingEvent result = parser.parse(sseData);
		assertEquals("raisonnement", result.contentDelta());
	}

	@Test
	public void testParse_contentDelta_contentOnly() {
		String sseData = "data: {\"choices\":[{\"delta\":{\"content\":\"réponse\"}}]}\n\n";
		StreamingEvent result = parser.parse(sseData);
		assertEquals("réponse", result.contentDelta());
	}

	@Test
	public void testParse_contentDelta_emptyData() {
		String sseData = "data: {}\n\n";
		StreamingEvent result = parser.parse(sseData);
		assertEquals("", result.contentDelta());
	}

	@Test
	public void testParse_contentDelta_noChoices() {
		String sseData = "data: {}\n\n";
		StreamingEvent result = parser.parse(sseData);
		assertEquals("", result.contentDelta());
	}

	@Test
	public void testParse_isDone_typeDone() {
		String sseData = "data: {\"type\":\"done\"}\n\n";
		StreamingEvent result = parser.parse(sseData);
		assertTrue(result.isDone());
	}

	@Test
	public void testParse_isDone_typeMessage() {
		String sseData = "data: {\"type\":\"message\"}\n\n";
		StreamingEvent result = parser.parse(sseData);
		assertFalse(result.isDone());
	}
}
