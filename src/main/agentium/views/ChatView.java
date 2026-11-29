package agentium.views;

import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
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
	private Composite conversationArea;
	private Text conversationText;
	private Text inputField;
	private Button sendButton;
	private Composite toolbar;

	@Inject
	IWorkbench workbench;

	@Override
	public void createPartControl(Composite parent) {
		contentComposite = new Composite(parent, 0); // SWT.NONE is 0
		contentComposite.setLayout(new GridLayout(1, false));
//		contentComposite.setLayout(new BorderLayout());

		// 1. Zone de conversation (Simple Composite avec Text qui a son propre scroll
		// interne possible via style)
		conversationArea = new Composite(contentComposite, 1); // SWT.BORDER is 1
//		conversationArea.setLayoutData(SWT.CENTER);
		conversationText = new Text(conversationArea, 2 | 3 | 1); // MULTI (2) | WRAP (3) | BORDER (1)
		conversationText.setText("--- Bienvenue dans Agentium ---\n");

		// 2. Barre d'outils (Toolbar) - Toujours visible au-dessus de la saisie
		toolbar = new Composite(contentComposite, 1); // SWT.BORDER is 1
		toolbar.setLayout(new GridLayout(6, false));
		createToolbar();

		// 3. Pied de page pour Saisie + Bouton Envoi
		Composite bottomRow = new Composite(contentComposite, 0); // SWT.NONE
		bottomRow.setLayout(new GridLayout(2, true)); // 2 colonnes (Input, Button)

		inputField = new Text(bottomRow, 1 | 4); // BORDER (1) | SINGLELINE (4)
		sendButton = new Button(bottomRow, 8); // SWT.PUSH is 8
		sendButton.setText("Envoyer");
		sendButton.addListener(8, e -> {
			appendMessage("Utilisateur", inputField.getText());
			inputField.setText("");
		});

		// LayoutData pour assurer que tout occupe l'espace disponible (en utilisant le
		// layout standard de GridLayout)
	}

//	private buildCenterT

	private void createToolbar() {
		Button btnNew = new Button(toolbar, 8); // SWT.PUSH is 8
		btnNew.setText("Nouveau Chat");

		Button btnMode = new Button(toolbar, 8);
		btnMode.setText("Mode (Ask/Plan/Agent)");

		Button btnModel = new Button(toolbar, 8);
		btnModel.setText("Modèle");

		Button btnCompress = new Button(toolbar, 8);
		btnCompress.setText("Compresser");

		Button btnConfig = new Button(toolbar, 8);
		btnConfig.setText("Configuration");

		Button btnHistory = new Button(toolbar, 8);
		btnHistory.setText("Historique");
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
