package agentium.views;

import java.io.IOException;
import java.net.URISyntaxException;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.eclipse.core.resources.IProject;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.KeyAdapter;
import org.eclipse.swt.events.KeyEvent;
import org.eclipse.swt.events.ModifyEvent;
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
import org.eclipse.ui.part.ViewPart;

import agentium.core.chat.ChatService;
import agentium.core.config.Settings;
import agentium.core.context.Context;
import agentium.core.mode.Mode;
import agentium.core.model.response.sse.Sse;
import agentium.core.session.SessionStore;
import agentium.views.conversation.Conversation;
import agentium.views.conversation.ConversationMessage;
import jakarta.inject.Inject;

/**
 * ChatView - Interface de discussion type "Copilot-like". Zone conversation + barre d'outils.
 * Câblage backend : un service {@link ChatService} injecté, appelé au clic Send en streaming (rendu token-par-token),
 * interruptible via le bouton Stop. Le texte IA est tamponné pendant la génération puis affiché en continu sans retours à la ligne vides entre chunks, avec renvoi automatique vers le bas.
 */
public class ChatView extends ViewPart {

	private ChatService chatService;
	private SessionStore sessionStore;
	private Settings settings;

	private Conversation conversation;
	private Text inputField;
	private Button sendButton;
	private Button newButton;

	private volatile boolean working = false;
	private HistoryCombo history;



	@Inject
	public void init(ChatService chatService, SessionStore sessionStore, Settings settings) {
		this.chatService = chatService;
		this.sessionStore = sessionStore;
		this.settings = settings;
	}

	@Override
	public void createPartControl(Composite parent) {
		Composite contentComposite = new Composite(parent, 0); // SWT.NONE is 0
		contentComposite.setLayout(new BorderLayout());

		addConversation(contentComposite);
		addControlPane(contentComposite);

	}

	private void addConversation(Composite parent) {
		conversation = new Conversation(parent);
	}

	private void addControlPane(Composite parent) {
		Composite controlPane = new Composite(parent, 0);
		controlPane.setLayoutData(new BorderData(SWT.BOTTOM));
		controlPane.setLayout(new BorderLayout());
		addContextPane(controlPane);
		addInputPane(controlPane);
		addButtonsPane(controlPane);
	}

	private void addContextPane(Composite parent) {
		Composite cointextPane = new Composite(parent, 0);
		cointextPane.setLayoutData(new BorderData(SWT.TOP));
		cointextPane.setLayout(new GridLayout(5, false));

		Button btnProject = new Button(cointextPane, SWT.PUSH);
		btnProject.setText(Optional.ofNullable(Context.getInstance().getProjectName()).orElse("None"));
		Context.getInstance().addProjectChangeListener((IProject project, Boolean pinned) -> {
			if (pinned) {
				btnProject.setText(project.getName() + " " + Icons.PIN);
			} else {
				btnProject.setText(project.getName());
			}
			btnProject.requestLayout();
		});
		btnProject.addSelectionListener(new SelectionAdapter() {
			@Override
			public void widgetSelected(SelectionEvent e) {
				Context.getInstance().togglePin();
			}
		});
		Button btnResource = new Button(cointextPane, SWT.PUSH);
		btnResource.setText(Icons.CLIP);
		Context.getInstance().addResourceChangeListener((ressource) -> {
			btnResource.setText(ressource.getName() + " " + Icons.CLIP);
			btnResource.requestLayout();
		});

	}

	private void addInputPane(Composite parent) {
		Composite inputPane = new Composite(parent, 0);
		inputPane.setLayoutData(new BorderData(SWT.CENTER));
		inputPane.setLayout(new BorderLayout());

		inputField = new Text(inputPane, SWT.BORDER | SWT.MULTI | SWT.WRAP);
		inputField.setLayoutData(new BorderData(SWT.CENTER));
		inputField.addKeyListener(new KeyAdapter() {
			@Override
			public void keyPressed(KeyEvent e) {
				if ((e.stateMask & SWT.CTRL) != 0 && e.keyCode == 13) {
					runChat();
				}
			}
		});

		Composite inputButtonPane = new Composite(inputPane, 0);
		inputButtonPane.setLayoutData(new BorderData(SWT.RIGHT));
		inputButtonPane.setLayout(new GridLayout(1, false));

		sendButton = new Button(inputButtonPane, SWT.PUSH);
		sendButton.setText(Icons.PLAY);
		sendButton.addSelectionListener(new SelectionAdapter() {
			@Override
			public void widgetSelected(SelectionEvent e) {
				runChat();
			}
		});
		Button stopButton = new Button(inputButtonPane, SWT.PUSH);
		stopButton.setText(Icons.STOP);
		stopButton.addSelectionListener(new SelectionAdapter() {
			@Override
			public void widgetSelected(SelectionEvent e) {
				stopCurrentRequest();
			}
		});
	}

	private void addButtonsPane(Composite parent) {
		Composite buttonsPane = new Composite(parent, 0);
		buttonsPane.setLayoutData(new BorderData(SWT.BOTTOM));
		buttonsPane.setLayout(new GridLayout(5, false));

		Combo mode = new Combo(buttonsPane, SWT.DEFAULT);
		mode.setItems(Arrays.stream(Mode.values()).map(Mode::name).toArray(s -> new String[s]));
		mode.setText(settings.getMode().name());
		mode.addModifyListener((@SuppressWarnings("unused") ModifyEvent e) -> {
			try {
				settings.setMode(mode.getText());
			} catch (IOException e1) {
				conversation.postError(e1);
			}
		});

		Combo model = new Combo(buttonsPane, SWT.DEFAULT);
		model.setText(settings.getModel());
		model.addModifyListener((@SuppressWarnings("unused") ModifyEvent e) -> {
			try {
				settings.setModel(model.getText());
				model.requestLayout();
			} catch (IOException | RuntimeException e1) {
				conversation.postError(e1);
			}
		});
		refreshModels(model);



		newButton = new Button(buttonsPane, SWT.PUSH);
		newButton.setText(Icons.WASTEBASKET);
		newButton.addSelectionListener(new SelectionAdapter() {
			@Override
			public void widgetSelected(SelectionEvent e) {
				chatService.stopCurrentRequest();
				chatService.newSession();
				conversation.clear();
				history.reset();
				onEndWorking();
				refreshModels(model);
			}
		});

		Button btnCompress = new Button(buttonsPane, SWT.PUSH);
		btnCompress.setText("Compresser");

		this.history = new HistoryCombo(buttonsPane, conversation, chatService, sessionStore);

	}

	private void refreshModels(Combo model) {
		new Thread(() -> {
			try {
				String current = settings.getModel();
				List<String> models = chatService.listModels();
				Display.getDefault().syncExec(() -> {
					model.setItems(models.toArray(s -> new String[s]));
					model.setText(current);
				});
			} catch (IOException | InterruptedException | URISyntaxException e) {
				conversation.postError(e);
			}
		}).start();
	}

	private void runChat() {
		String query = inputField.getText().trim();
		if (query.isEmpty() || working || !Context.getInstance().isValued())
			return;

		conversation.postMessage(new ConversationMessage("query").message(query));
		inputField.setText("");
		sendButton.setEnabled(false);

		new Thread(() -> {
			try {
				chatService.chat(query, this::onSse);
				history.refreshItems();
			} catch (Exception ex) {
				conversation.postError(ex);
			} finally {
				onEndWorking();
			}
		}).start();
	}

	private void stopCurrentRequest() {
		chatService.stopCurrentRequest();
		onEndWorking();
	}

	private void onSse(Sse event) {
		if (!event.isDone()) {
			conversation.handle(event);
			if (event.getTimings() != null) {
				Display
						.getDefault()
						.syncExec(() -> {
							newButton.setText(event.getTimings().getCacheN() / 1000 + "k " + Icons.WASTEBASKET);
							newButton.requestLayout();
						});
			}
		}
	}

	private void onEndWorking() {
		working = false;
		Display.getDefault().syncExec(() -> sendButton.setEnabled(true));
	}

	@Override
	public void setFocus() {
		inputField.setFocus();
	}
}
