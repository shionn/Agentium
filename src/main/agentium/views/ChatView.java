package agentium.views;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.e4.core.contexts.ContextInjectionFactory;
import org.eclipse.e4.core.contexts.IEclipseContext;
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
import agentium.core.model.ChatMessage;


import agentium.core.chat.ChatService;
import agentium.core.client.LlmClient.StreamingEvent;
import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;

/**
 * ChatView - Interface de discussion type "Copilot-like". Zone conversation + barre d'outils.
 * Câblage backend : un service {@link ChatService} injecté, appelé au clic Send en streaming (rendu token-par-token),
 * interruptible via le bouton Stop.
 */
public class ChatView extends ViewPart {

	private Composite contentComposite;
	private Text conversationText;
	private Text inputField;
	private Button sendButton;
	private Button stopButton;

	@Inject
	IWorkbench workbench;

	private ChatService chatService;
	private List<ChatMessage> history = new ArrayList<>();
	private volatile boolean working = false;

	@Inject
	@PostConstruct
	public void init(IEclipseContext eclipseContext) {
		chatService = ContextInjectionFactory.make(ChatService.class, eclipseContext);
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
		conversationText = new Text(parent, 2 | 3 | 1); // MULTI (2) | WRAP (3) | BORDER (1)
		conversationText.setLayoutData(new BorderData(SWT.CENTER));
		conversationText.setText("--- Bienvenue dans Agentium ---\n");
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

		Display.getDefault().syncExec(() -> appendMessage("Utilisateur", query));
		history.add(new ChatMessage());
		history.get(history.size() - 1).setRole("user");
		history.get(history.size() - 1).setContent(query);
		inputField.setText("");
		sendButton.setEnabled(false);

		new Thread(() -> {
			try {
				chatService.chat(query, history, this::appendDelta);
			} catch (Exception ex) {
				Display.getDefault().syncExec(() -> appendMessage("IA", "Erreur : " + ex.getMessage()));
			} finally {
				sendButton.setEnabled(true);
				working = false;
			}
		}).start();
	}

	private void stopCurrentRequest() {
		if (!working) return; // rien à interrompre si aucune génération en cours
		chatService.stopCurrentRequest(); // coupe le socket : la lecture SSE s'arrête, slot serveur libéré
		try { Display.getDefault().syncExec(() -> appendMessage("IA", "Requête interrompue")); } catch (Exception ignore) {}
	}

	private void appendDelta(StreamingEvent event) {
		String delta = event.contentDelta();
		if (!delta.isEmpty()) {
			Display.getDefault().syncExec(() -> appendMessage("IA", delta)); // boucle sur IA : conserve la bulle partiale (copilot-style)
		}
	}

	private void appendMessage(String role, String text) {
		String prefix = "";
		if ("Utilisateur".equals(role)) {
			prefix = "[MOI] ";
		} else if ("Réflexion".equals(role)) {
			prefix = "[RÉFLEXION] ";
		} else if ("IA".equals(role)) {
			prefix = "[IA] ";
		}

		conversationText.setText(conversationText.getText() + "\n" + prefix + text + "\n");
	}

	@Override
	public void setFocus() {
		inputField.setFocus();
	}
}
