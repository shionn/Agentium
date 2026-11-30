package agentium.views;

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

import agentium.core.chat.ChatService;
import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;

/**
 * ChatView - Interface de discussion type "Copilot-like". Zone conversation + barre d'outils.
 * Câblage backend : un service {@link ChatService} injecté, appelé au clic Send (non-streaming).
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
			@Override public void widgetSelected(SelectionEvent e) { Thread.currentThread().interrupt(); }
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
		if (query.isEmpty()) return;

		Display.getDefault().syncExec(() -> appendMessage("Utilisateur", query));
		inputField.setText("");
		sendButton.setEnabled(false);

		new Thread(() -> {
			try {
				String reply = chatService.chat(query, java.util.List.of());
				Display.getDefault().syncExec(() -> appendMessage("IA", reply));
			} catch (Exception ex) {
				Display.getDefault().syncExec(() -> appendMessage("IA", "Erreur : " + ex.getMessage()));
			} finally {
				sendButton.setEnabled(true);
			}
		}).start();
	}

	private void appendMessage(String role, String text) {
		String prefix = "";
		if ("Utilisateur".equals(role)) {
			prefix = "[MOI] ";
		} else if ("Réflexion".equals(role)) {
			prefix = "[RÉFLEXION] ";
		} else {
			prefix = "[IA] ";
		}

		conversationText.setText(conversationText.getText() + "\n" + prefix + text + "\n");
	}

	@Override
	public void setFocus() {
		inputField.setFocus();
	}
}
