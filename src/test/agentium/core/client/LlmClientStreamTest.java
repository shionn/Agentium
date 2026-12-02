package agentium.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import agentium.core.client.stream.StreamingEvent;

/**
 * Test unitaires pour la méthode {@code stream} de {@code LlmClient}.
 */
public class LlmClientStreamTest {

	private static class StreamingEventCollector implements java.util.function.Consumer<StreamingEvent> {
		private final List<StreamingEvent> events = new ArrayList<>();

		@Override
		public void accept(StreamingEvent event) {
			events.add(event);
		}

		public List<StreamingEvent> getEvents() {
			return events;
		}

		public int size() {
			return events.size();
		}
	}

	@Test
	public void testStreamReceivesAllEvents() throws IOException, InterruptedException {
		// Given
		FakeHttpUrlConnectionBuilder builder = new FakeHttpUrlConnectionBuilder()
			.line("data: {\"type\":\"message\",\"choices\":[{\"delta\":{\"reasoning_content\":\"Bonjour\"}}]}")
			.line("data: {\"type\":\"message\",\"choices\":[{\"delta\":{\"reasoning_content\":\" \"}}]}")
			.line("data: {\"type\":\"message\",\"choices\":[{\"delta\":{\"reasoning_content\":\"Monde\"}}]}")
			.line("data: {\"type\":\"done\"}");

		FakeSettings settings = new FakeSettings();
		LlmClient client = new LlmClient(builder, settings);

		StreamingEventCollector collector = new StreamingEventCollector();

		// When
		ChatCompletionRequest request = new ChatCompletionRequest.Builder("test-model")
			.messages(List.of(SystemMessage.of("test")))
			.build();
		client.stream(request, collector);

		// Then
		assertTrue(collector.size() >= 3, "Doit recevoir au moins 3 événements de contenu");
		StreamingEvent first = collector.getEvents().get(0);
		assertEquals("message", first.getType());
		assertEquals("Bonjour", first.contentDelta());
	}

	@Test
	public void testStreamHandlesDoneEvent() throws IOException, InterruptedException {
		// Given
		FakeHttpUrlConnectionBuilder builder = new FakeHttpUrlConnectionBuilder()
			.line("data: {\"type\":\"message\",\"choices\":[{\"delta\":{\"reasoning_content\":\"Hello\"}}]}")
			.line("data: {\"type\":\"done\"}");

		FakeSettings settings = new FakeSettings();
		LlmClient client = new LlmClient(builder, settings);

		StreamingEventCollector collector = new StreamingEventCollector();

		// When
		ChatCompletionRequest request = new ChatCompletionRequest.Builder("test-model")
			.messages(List.of(SystemMessage.of("test")))
			.build();
		client.stream(request, collector);

		// Then
		assertFalse(collector.getEvents().get(collector.size() - 1).isDone());
	}

	@Test
	public void testStreamThrowsOnNon200Response() throws IOException, InterruptedException {
		// Given
		FakeHttpUrlConnectionBuilder builder = new FakeHttpUrlConnectionBuilder()
			.line("data: error")
			.responseCode(500);
		FakeSettings settings = new FakeSettings() {
			@Override public String getEndpoint() { return "http://test"; }
			@Override public String getApiKey() { return "test"; }
			@Override public String getModel() { return "test"; }
			@Override public int getConnectTimeoutMs() { return 1000; }
			@Override public int getReadTimeoutMs() { return 1000; }
			@Override public int getMaxRetries() { return 0; }
		};
		LlmClient client = new LlmClient(builder, settings);

		StreamingEventCollector collector = new StreamingEventCollector();

		// When/Then
		ChatCompletionRequest request = new ChatCompletionRequest.Builder("test-model")
			.messages(List.of(SystemMessage.of("test")))
			.build();
		IOException exception = assertThrows(IOException.class, () -> client.stream(request, collector));
		assertTrue(exception.getMessage().contains("HTTP 500"), "Doit contenir une erreur HTTP 500");
	}

	/**
	 * Helper pour créer un message système.
	 */
	private static class SystemMessage {
		private static final String SYSTEM_PREFIX = "system:";
		private final String content;

		private SystemMessage(String content) {
			this.content = content;
		}

		public static SystemMessage of(String content) {
			return new SystemMessage(content);
		}

		@Override
		public String toString() {
			return SYSTEM_PREFIX + content;
		}
	}
}
