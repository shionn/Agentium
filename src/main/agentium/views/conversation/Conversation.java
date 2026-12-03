package agentium.views.conversation;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.eclipse.swt.SWT;
import org.eclipse.swt.browser.Browser;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;

import com.google.gson.Gson;

import agentium.core.client.stream.Sse;
import agentium.core.client.stream.Sse.Choice;

public class Conversation {

	private Browser view;

	public Conversation(Composite parent) {
		this.view = new Browser(parent, SWT.DEFAULT);
		loadHtml();
	}

	private void loadHtml() {
		try (InputStream is = Thread
				.currentThread()
				.getContextClassLoader()
				.getResourceAsStream("META-INF/chat.html");) {
			var html = new String(is.readAllBytes(), StandardCharsets.UTF_8);
			view.setText(html);
			postMessage(new ConversationMessage("setTheme").theme("dark"));
		} catch (IOException e) {
			view.setText(e.getMessage());
		}
	}

	public void postMessage(ConversationMessage message) {
		String json = new Gson().toJson(message);
		String cmd = "window.dispatchEvent(new MessageEvent('message', {data: " + json + "}));";
		Display.getDefault().syncExec(() -> view.execute(cmd));
	}

	public void handle(Sse event) {
		event.getChoices().stream().map(Choice::getDelta).forEach(delta -> {
			if (delta.getReasoningContent() != null) {
				postMessage(new ConversationMessage("reasoning").message(delta.getReasoningContent()));
			}
			if (delta.getContent() != null) {
				postMessage(new ConversationMessage("content").message(delta.getContent()));
			}
		});
		;
	}

}



