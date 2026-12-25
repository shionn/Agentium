package agentium.core.client.stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;

import org.junit.jupiter.api.Test;

import agentium.core.model.response.sse.Sse;
import agentium.core.model.response.sse.SseReader;

/**
 * Regression tests for the SSE keep-alive incident: llama.cpp sends ':' comment lines
 * during prompt processing (before the first token). They must be skipped, not parsed —
 * previously this threw IOException("invalide data <:>").
 */
public class SseReaderTest {

	private SseReader readerOf(String... lines) {
		StringBuilder sb = new StringBuilder();
		for (String line : lines) {
			sb.append(line).append('\n');
		}
		return new SseReader(new BufferedReader(new StringReader(sb.toString())));
	}

	@Test
	public void testReadSkipsKeepAliveComments() throws IOException {
		SseReader reader = readerOf(":", "data: {\"choices\":[{\"delta\":{\"content\":\"hello\"}}]}", ":");
		Sse sse = reader.read();
		assertEquals("hello", sse.getChoices().get(0).getDelta().getContent());
		assertNull(reader.read());
	}

	@Test
	public void testReadOnlyKeepAlivesReturnsNull() throws IOException {
		SseReader reader = readerOf(":", ": keep-alive", ":");
		assertNull(reader.read());
	}

	@Test
	public void testReadEmptyLinesAndCommentsMixed() throws IOException {
		SseReader reader = readerOf("", ":", "data: {\"choices\":[{\"delta\":{\"content\":\"x\"}}]}", "");
		Sse sse = reader.read();
		assertFalse(sse.isDone());
		assertEquals("x", sse.getChoices().get(0).getDelta().getContent());
		assertNull(reader.read());
	}

	@Test
	public void testReadDoneEventStillWorks() throws IOException {
		SseReader reader = readerOf("data: [DONE]");
		assertTrue(reader.read().isDone());
	}

	@Test
	public void testReadInvalidDataStillThrows() throws IOException {
		SseReader reader = readerOf("event: message");
		assertThrows(IOException.class, reader::read);
	}

}