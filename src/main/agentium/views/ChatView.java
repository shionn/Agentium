package agentium.views;

import org.eclipse.swt.SWT;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.layout.BorderData;
import org.eclipse.swt.layout.BorderLayout;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.part.ViewPart;

import agentium.core.chat.ChatService;
import agentium.core.client.stream.Sse;
import agentium.views.conversation.Conversation;
import agentium.views.conversation.ConversationMessage;
import jakarta.inject.Inject;

/**
 * ChatView - Interface de discussion type "Copilot-like". Zone conversation + barre d'outils.
 * Câblage backend : un service {@link ChatService} injecté, appelé au clic Send en streaming (rendu token-par-token),
 * interruptible via le bouton Stop. Le texte IA est tamponné pendant la génération puis affiché en continu sans retours à la ligne vides entre chunks, avec renvoi automatique vers le bas.
 */
public class ChatView extends ViewPart {

	private IWorkbench workbench;
	private ChatService chatService;

	private Composite contentComposite;
	private Conversation conversation;
	private Text inputField;
	private Button sendButton;
	private Button stopButton;

	private volatile boolean working = false;

	@Inject
	public void init(ChatService chatService, IWorkbench workbench) {
		this.chatService = chatService;
		this.workbench = workbench;
	}

	@Override
	public void createPartControl(Composite parent) {
		contentComposite = new Composite(parent, 0); // SWT.NONE is 0
		contentComposite.setLayout(new BorderLayout());

		addConversation(contentComposite);
		addControlPane(contentComposite);

		wireSendButton();
	}

	private void wireSendButton() {
		sendButton.addSelectionListener(new SelectionAdapter() {
			@Override public void widgetSelected(SelectionEvent e) { runChat(); }
		});
		stopButton.addSelectionListener(new SelectionAdapter() {
			@Override public void widgetSelected(SelectionEvent e) { stopCurrentRequest(); }
		});
	}

	private void addConversation(Composite parent) {
		conversation = new Conversation(parent);
	}

	private void addControlPane(Composite parent) {
		Composite controlPane = new Composite(parent, 0);
		controlPane.setLayoutData(new BorderData(SWT.BOTTOM));
		controlPane.setLayout(new BorderLayout());
		addInputPane(controlPane);
		addButtonsPane(controlPane);
	}

	private void addInputPane(Composite parent) {
		Composite inputPane = new Composite(parent, 0);
		inputPane.setLayoutData(new BorderData(SWT.TOP));
		inputPane.setLayout(new BorderLayout());
		inputField = new Text(inputPane, SWT.BORDER | SWT.MULTI);
		inputField.setLayoutData(new BorderData(SWT.CENTER));

		Composite inputButtonPane = new Composite(inputPane, 0);
		inputButtonPane.setLayoutData(new BorderData(SWT.RIGHT));
		inputButtonPane.setLayout(new GridLayout(1, false));

		sendButton = new Button(inputButtonPane, SWT.PUSH);
		sendButton.setText(Icons.PLAY);
		stopButton = new Button(inputButtonPane, SWT.PUSH);
		stopButton.setText(Icons.STOP);
	}

	private void addButtonsPane(Composite parent) {
		Composite buttonsPane = new Composite(parent, 0);
		buttonsPane.setLayoutData(new BorderData(SWT.BOTTOM));
		buttonsPane.setLayout(new GridLayout(5, false));

		Combo mode = new Combo(buttonsPane, 0);
		mode.setItems("Ask", "Agent", "Plan");

		Combo model = new Combo(buttonsPane, 0);
		model.setItems("Model 1", "Model 2");

		Button btnNew = new Button(buttonsPane, SWT.PUSH);
		btnNew.setText("Nouveau Chat");

		Button btnCompress = new Button(buttonsPane, SWT.PUSH);
		btnCompress.setText("Compresser");

		Button btnHistory = new Button(buttonsPane, SWT.PUSH);
		btnHistory.setText("Historique");
	}

	private void runChat() {
		String query = inputField.getText().trim();
		if (query.isEmpty() || working) return; // une génération est déjà en cours : on ignore le clic Send

		conversation.postMessage(new ConversationMessage("query").message(query));
		inputField.setText("");
		sendButton.setEnabled(false);

		new Thread(() -> {
			try {
				chatService.chat(query, this::onSse);
			} catch (Exception ex) {
				conversation.postMessage(new ConversationMessage("error").message(ex.getMessage()));
				Display.getDefault().syncExec(() -> sendButton.setEnabled(true));
			} finally {
				working = false;
			}
		}).start();
	}

	private void stopCurrentRequest() {
		chatService.stopCurrentRequest();
		working = false;
		Display.getDefault().syncExec(() -> sendButton.setEnabled(true));
	}

	private void onSse(Sse event) {
		if (event.isDone()) {
			working = false;
			Display.getDefault().syncExec(() -> sendButton.setEnabled(true));
		} else {
			conversation.handle(event);
		}
	}

	@Override
	public void setFocus() {
		inputField.setFocus();
	}
}
