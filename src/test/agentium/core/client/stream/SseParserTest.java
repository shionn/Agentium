package agentium.core.client.stream;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import org.junit.jupiter.api.Test;

public class SseParserTest {

	private final SseParser parser = new SseParser();

	@Test
	public void testParse_jsonDataWithChoices() throws IOException {
		String sseData = "data: {\"choices\":[{\"delta\":{\"reasoning_content\":\"raisonnement\",\"content\":\"réponse\"}}]}\n\n";
		Sse result = parser.parse(sseData);
		Sse.Delta delta = firstDelta(result);
		assertEquals("raisonnement", delta.getReasoningContent());
		assertEquals("réponse", delta.getContent());
	}

	@Test
	public void testParse_jsonDataWithReasoningOnly() throws IOException {
		String sseData = "data: {\"choices\":[{\"delta\":{\"reasoning_content\":\"raisonnement\"}}]}\n\n";
		Sse result = parser.parse(sseData);
		assertEquals("raisonnement", firstDelta(result).getReasoningContent());
		assertNull(firstDelta(result).getContent());
	}

	@Test
	public void testParse_jsonDataWithContentOnly() throws IOException {
		String sseData = "data: {\"choices\":[{\"delta\":{\"content\":\"réponse\"}}]}\n\n";
		Sse result = parser.parse(sseData);
		assertEquals("réponse", firstDelta(result).getContent());
		assertNull(firstDelta(result).getReasoningContent());
	}

	@Test
	public void testParse_renderedText_reasoningAndContent() throws IOException {
		String sseData = "data: {\"choices\":[{\"delta\":{\"reasoning_content\":\"raisonnement\",\"content\":\"réponse\"}}]}\n\n";
		assertEquals("raisonnementréponse", parser.parse(sseData).renderedText());
	}

	@Test
	public void testParse_renderedText_reasoningOnly() throws IOException {
		String sseData = "data: {\"choices\":[{\"delta\":{\"reasoning_content\":\"raisonnement\"}}]}\n\n";
		assertEquals("raisonnement", parser.parse(sseData).renderedText());
	}

	@Test
	public void testParse_renderedText_contentOnly() throws IOException {
		String sseData = "data: {\"choices\":[{\"delta\":{\"content\":\"réponse\"}}]}\n\n";
		assertEquals("réponse", parser.parse(sseData).renderedText());
	}

	@Test
	public void testParse_renderedText_emptyJson() throws IOException {
		Sse result = parser.parse("data: {}\n\n");
		assertTrue(result.getChoices() == null || result.getChoices().isEmpty());
		assertEquals("", result.renderedText());
	}

	@Test
	public void testParse_isDone_typeMessage() throws IOException {
		assertFalse(parser.parse("data: {\"type\":\"message\"}\n\n").isDone());
	}

	@Test
	public void testParse_doneMarkerMapsToIsDone() throws IOException {
		Sse result = parser.parse("data: [DONE]\n\n");
		assertTrue(result.isDone());
		assertEquals("", result.renderedText());
	}

	@Test
	public void testParse_emptyDataMapsToIsDone() throws IOException {
		Sse result = parser.parse("data: \n\n");
		assertTrue(result.isDone());
		assertEquals("", result.renderedText());
	}

	@Test
	public void testParse_invalidJsonThrowsIOException() throws IOException {
		assertThrows(IOException.class, () -> parser.parse("data: {invalid json}\n\n"));
	}

	private Sse.Delta firstDelta(Sse sse) {
		return (sse.getChoices() != null && !sse.getChoices().isEmpty()) ? sse.getChoices().get(0).getDelta() : null;
	}
}
