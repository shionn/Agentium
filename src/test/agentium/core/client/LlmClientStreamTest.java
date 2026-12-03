package agentium.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import agentium.core.client.stream.Sse;

public class LlmClientStreamTest {

	private static class SseCollector implements java.util.function.Consumer<Sse> {
		private final List<Sse> sses = new ArrayList<>();

		@Override
		public void accept(Sse event) {
			sses.add(event);
		}

		public List<Sse> getSses() {
			return sses;
		}

		public int size() {
			return sses.size();
		}
	}

	@Test
	public void testStreamReceivesAllEvents() throws IOException, InterruptedException {
		FakeHttpUrlConnectionBuilder builder = new FakeHttpUrlConnectionBuilder()
			.line("data: {\"type\":\"message\",\"choices\":[{\"delta\":{\"reasoning_content\":\"Bonjour\"}}]}")
			.line("data: {\"type\":\"message\",\"choices\":[{\"delta\":{\"reasoning_content\":\" \"}}]}")
			.line("data: {\"type\":\"message\",\"choices\":[{\"delta\":{\"reasoning_content\":\"Monde\"}}]}")
			.line("data: {\"type\":\"done\"}");

		FakeSettings settings = new FakeSettings();
		LlmClient client = new LlmClient(builder, settings);

		SseCollector collector = new SseCollector();

		ChatCompletionRequest request = new ChatCompletionRequest.Builder("test-model")
			.messages(List.of("system:test"))
			.build();
		client.stream(request, collector);

		System.out.println("Collector size: " + collector.size());
		for (int i = 0; i < collector.size(); i++) {
			System.out.println("Event " + i + ": " + collector.getSses().get(i).renderedText());
		}

		assertTrue(collector.size() == 4, "Doit recevoir exactement 4 événements SSE");
		Sse first = collector.getSses().get(0);
		assertEquals("Bonjour", first.renderedText());
	}

	@Test
	public void testStreamDoneNotDeliveredToCallback() throws IOException, InterruptedException {
		FakeHttpUrlConnectionBuilder builder = new FakeHttpUrlConnectionBuilder()
			.line("data: {\"type\":\"message\",\"choices\":[{\"delta\":{\"reasoning_content\":\"Hello\"}}]}")
			.line("data: {\"type\":\"done\"}");

		FakeSettings settings = new FakeSettings();
		LlmClient client = new LlmClient(builder, settings);

		SseCollector collector = new SseCollector();

		ChatCompletionRequest request = new ChatCompletionRequest.Builder("test-model")
			.messages(List.of("system:test"))
			.build();
		client.stream(request, collector);

		assertFalse(collector.getSses().get(collector.size() - 1).isDone(), "Dernier événement n'est pas done");
	}

	@Test
	public void testStreamThrowsOnNon200Response() throws IOException, InterruptedException {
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

		SseCollector collector = new SseCollector();

		ChatCompletionRequest request = new ChatCompletionRequest.Builder("test-model")
			.messages(List.of("system:test"))
			.build();
		IOException exception = assertThrows(IOException.class, () -> client.stream(request, collector));
		assertTrue(exception.getMessage().contains("HTTP 500"), "Doit contenir une erreur HTTP 500");
	}
}
