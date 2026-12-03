package agentium.views;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.swt.SWT;
import org.eclipse.swt.browser.Browser;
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

import com.google.gson.Gson;

import agentium.core.chat.ChatService;
import agentium.core.client.stream.StreamingEvent;
import agentium.core.model.ChatMessage;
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
//	private Text conversationText;
	private Browser conversation;
	private Text inputField;
	private Button sendButton;
	private Button stopButton;

	private List<ChatMessage> history = new ArrayList<>();
	private volatile boolean working = false;
	/** Tampon du texte IA en cours (deltas SSE concaténés) ; permet un affichage continu sans retours à la ligne vides entre chunks et un seul renvoi vers le bas. */
	private StringBuilder iaText = new StringBuilder();

	// besoin d'un constructeur sans argument, on inuject via init.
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
		conversation = new Browser(parent, SWT.DEFAULT);
		try (InputStream is = Thread
				.currentThread()
				.getContextClassLoader()
				.getResourceAsStream("META-INF/chat.html");) {
			var html = new String(is.readAllBytes(), StandardCharsets.UTF_8);
			conversation.setText(html);
			postMessage(new ChatBrowserMessage("setTheme").theme("dark"));
		} catch (IOException e) {
			conversation.setText(e.getMessage());
		}
//		conversationText = new Text(parent, SWT.WRAP | SWT.MULTI | SWT.BORDER);
//		conversationText.setLayoutData(new BorderData(SWT.CENTER));
//		conversationText.setText("--- Bienvenue dans Agentium ---\n");
//		conversationText.setScrollbarsMode(SWT.SCROLL_LINE);
//		conversationText.setEditable(false);
	}

	private void postMessage(ChatBrowserMessage message) {
		String json = new Gson().toJson(message);
		Display
				.getDefault()
				.syncExec(() -> conversation
						.execute("window.dispatchEvent(new MessageEvent('message', {data: " + json + "}));"));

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
				postMessage(new ChatBrowserMessage("error").message(ex.getMessage()));
				Display.getDefault().syncExec(() -> appendMessage("IA", "Erreur : " + ex.getMessage()));
			} finally { // finalise le message IA en cours dans l'historique puis réinitialise le tampon pour le prochain chat
				Display.getDefault().syncExec(() -> finalizeIa());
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
		postMessage(new ChatBrowserMessage("delta").delta(delta));
		/*String delta = event.contentDelta();
		if (!delta.isEmpty()) { // concatène les tokens sans séparation (un seul message IA continu, copilot-style) ; refreshConversation() renvoie ensuite vers le bas
			Display.getDefault().syncExec(() -> {
				iaText.append(delta);
				refreshConversation();
			});
		}*/
	}

	private void finalizeIa() { // déplace le texte IA partiels dans l'historique (message continu) puis vide le tampon pour ne pas polluer les prochains tours
		if (iaText.length() > 0) {
			history.add(new ChatMessage());
			history.get(history.size() - 1).setRole("assistant");
			history.get(history.size() - 1).setContent(iaText.toString());
		}
		iaText.setLength(0);
		refreshConversation();
		sendButton.setEnabled(true);
	}

	private void refreshConversation() { // reconstruit l'affichage depuis l'historique + tampon IA en cours, puis renvoie vers le bas (autoscroll)
		StringBuilder sb = new StringBuilder("--- Bienvenue dans Agentium ---\n");
		for (ChatMessage m : history) {
			String role = "Utilisateur".equals(m.getRole()) ? "[MOI] " : ("IA".equals(m.getRole()) ? "[IA] " : "");
			sb.append(role).append(m.getContent()).append('\n');
		}
		// TODO conversationText.setText(sb.toString());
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

		// TODO conversationText.setText(conversationText.getText() + "\n" + prefix + text + "\n");
	}

	@Override
	public void setFocus() {
		inputField.setFocus();
	}
}
