package agentium.views.conversation;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import org.eclipse.core.runtime.FileLocator;
import org.eclipse.core.runtime.Path;
import org.eclipse.swt.SWT;
import org.eclipse.swt.browser.Browser;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.osgi.framework.FrameworkUtil;

import com.google.gson.Gson;

import agentium.core.model.request.Message;
import agentium.core.model.response.sse.Sse;
import agentium.core.model.response.sse.Sse.Choice;
import agentium.core.model.response.sse.Sse.Choice.Delta.ToolCall;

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
			html = replacePath(html);
			view.setText(html);
		} catch (IOException e) {
			view.setText(e.getMessage());
		}
	}

	private String replacePath(String html) throws IOException {
		URL base = FileLocator.find(FrameworkUtil.getBundle(getClass()), new Path("META-INF"));
		String basePath = FileLocator.toFileURL(base).toString();
		return html.replace("META-INF/", basePath);
	}

	public void postMessage(ConversationMessage message) {
		String json = new Gson().toJson(message);
		String cmd = "window.dispatchEvent(new MessageEvent('message', {data: " + json + "}));";
		Display.getDefault().syncExec(() -> view.execute(cmd));
	}

	public void postError(Exception e) {
		StringWriter writer = new StringWriter();
		e.printStackTrace(new PrintWriter(writer));
		e.printStackTrace();
		postMessage(new ConversationMessage("error").message(e.getMessage() + "\n" + writer.toString()));
	}

	public void handle(Sse event) {
		event.getChoices().stream().map(Choice::getDelta).forEach(delta -> {
			if (delta.getReasoningContent() != null) {
				postMessage(new ConversationMessage("reasoning").message(delta.getReasoningContent()));
			}
			if (delta.getContent() != null) {
				postMessage(new ConversationMessage("content").message(delta.getContent()));
			}
			if (delta.getToolCalls() != null) {
				for (ToolCall call : delta.getToolCalls()) {
					postToolCall(call);
				}
			}
		});
		;
	}

	private String previousId = null;
	private void postToolCall(ToolCall call) {
		boolean forceNew = previousId == null || call.getId() != null && !call.getId().equals(previousId);
		if (forceNew) {
			previousId = call.getId();
		}
		String message = "";
		if (call.getFunction().getName() != null) {
			message += call.getFunction().getName() + " :: ";
		}
		if (call.getFunction().getArguments() != null) {
			message += call.getFunction().getArguments();
		}
		postMessage(new ConversationMessage("tool-call").message(message).forceNew(forceNew));
	}

	public void clear() {
		postMessage(new ConversationMessage("clear"));
	}

	public void replay(List<Message> messages) {
		clear();
		messages.stream().forEach(message -> {
			switch (message.getRole()) {
			case "user":
				String userMessage = message.getContent().getLast().getText();
				postMessage(new ConversationMessage("query").message(userMessage));
				break;
			case "tool":
				// Nothing to do
				break;
			case "assistant":
				Optional.ofNullable(message.getContent()).stream().flatMap(List::stream).forEach(c -> {
					String assistantMessage = c.getText();
					postMessage(new ConversationMessage("content").message(assistantMessage));
				});
				Optional.ofNullable(message.getToolCalls()).stream().flatMap(List::stream).forEach(this::postToolCall);
				break;
			default:
				throw new IllegalArgumentException("Unexpected value: " + message.getRole());
			}
		});
	}

}
