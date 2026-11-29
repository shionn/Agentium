package agentium.views;

import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.BorderData;
import org.eclipse.swt.layout.BorderLayout;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.part.ViewPart;

import jakarta.inject.Inject;

/**
 * ChatView - Interface de discussion type "Copilot-like". Focus : UI
 * uniquement, sans câblage backend pour le moment.
 */
public class ChatView extends ViewPart {

	private Composite contentComposite;
	private Text conversationText;
	private Text inputField;

	@Inject
	IWorkbench workbench;

	@Override
	public void createPartControl(Composite parent) {
		contentComposite = new Composite(parent, 0); // SWT.NONE is 0
		contentComposite.setLayout(new BorderLayout());

		addConversation(contentComposite);
		addControlPane(contentComposite);

		// Rendu factice initial
		populateMockConversation();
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

		Button sendButton = new Button(inputButtonPane, SWT.PUSH);
		sendButton.setText(Icons.PLAY);
		Button stopButton = new Button(inputButtonPane, SWT.PUSH);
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

	private void populateMockConversation() {
		conversationText
				.setText("[IA] Bonjour ! Comment puis-je vous aider sur le projet Agentium aujourd'hui ?\n\n"
						+ "[MOI] Je voudrais créer une interface de chat qui ressemble à Copilot.\n\n"
						+ "[IA] C'est un excellent point de départ. J'ai déjà structuré la vue principale avec "
						+ "une zone de conversation, une barre d'outils fixe et le champ de saisie.\n\n"
						+ "[MOI] Est-ce que tu peux gérer les bulles colorées ?\n\n"
						+ "[IA] Oui, j'ai prévu des préfixes distincts pour chaque rôle (Utilisateur, Réflexion, IA) "
						+ "qui permettront de différencier visuellement les messages dans le thread.\n\n"
						+ "[MOI] Parfait. On va rester sur du Swing/SWT pur sans Maven comme convenu.");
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
