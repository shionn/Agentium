package agentium.core.client.stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;

import org.junit.jupiter.api.Test;

import agentium.core.model.response.sse.Sse;
import agentium.core.model.response.sse.SseParser;

public class SseParserTest {

	private final SseParser parser = new SseParser();

	@Test
	public void testParse_jsonDataWithChoices() throws IOException {
		String sseData = "data: {\"choices\":[{\"delta\":{\"reasoning_content\":\"raisonnement\",\"content\":\"réponse\"}}]}\n\n";
		Sse result = parser.parse(sseData);
		Sse.Choice.Delta delta = firstDelta(result);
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
	public void testParse_isDone_typeMessage() throws IOException {
		assertFalse(parser.parse("data: {\"type\":\"message\"}\n\n").isDone());
	}

	@Test
	public void testParse_invalidJsonThrowsIOException() throws IOException {
		assertThrows(IOException.class, () -> parser.parse("data: {invalid json}\n\n"));
	}

	private Sse.Choice.Delta firstDelta(Sse sse) {
		return (sse.getChoices() != null && !sse.getChoices().isEmpty()) ? sse.getChoices().get(0).getDelta() : null;
	}
}
