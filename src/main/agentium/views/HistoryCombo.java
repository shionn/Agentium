package agentium.views;

import java.io.IOException;

import org.eclipse.jface.dialogs.InputDialog;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.MouseAdapter;
import org.eclipse.swt.events.MouseEvent;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;

import agentium.core.chat.ChatService;
import agentium.core.session.Session;
import agentium.core.session.SessionStore;
import agentium.views.conversation.Conversation;

public class HistoryCombo {

	private static final int COMBO_MAX_WIDTH = 150;
	private static final int MAX_TITLE_LENGTH = 50;
	private static final int SESSION_LIMIT = 20;
	private Combo combo;
	private SessionStore sessionStore;

	public HistoryCombo(Composite parent, Conversation conversation, ChatService chatService,
			SessionStore sessionStore) {
		this.sessionStore = sessionStore;
		this.combo = new Combo(parent, SWT.DEFAULT);
		this.combo.setText("Historique");
		this.combo.addSelectionListener(new SelectionAdapter() {
			@Override
			public void widgetSelected(SelectionEvent e) {
				int index = combo.getSelectionIndex();
				if (index >= 0 && index < SESSION_LIMIT) {
					Session session = sessionStore.listLastSession(SESSION_LIMIT).get(index);
					chatService.loadSession(session);
					conversation.replay(session.messages());
				}
			}
		});
		this.combo.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseUp(MouseEvent event) {
				if (event.button == 3 && sessionStore.isSessionOpen()) {
					try {
						rename();
					} catch (IOException e) {
						conversation.postError(e);
					}
				}
			}
		});
		GridData gridData = new GridData(SWT.LEFT, SWT.CENTER, false, false);
		gridData.widthHint = COMBO_MAX_WIDTH;
		this.combo.setLayoutData(gridData);

		refreshItems();
	}

	public void refreshItems() {
		Display.getDefault().syncExec(() -> {
			this.combo
					.setItems(sessionStore
					.listLastSession(SESSION_LIMIT)
					.stream()
					.map(Session::getDisplayName)
					.toArray(size -> new String[size]));
			if (sessionStore.isSessionOpen()) {
				this.combo.setText(sessionStore.getCurrentSession().getDisplayName());
			}
		});
	}

	private void rename() throws IOException {
		InputDialog dialog = new InputDialog(this.combo.getShell(), "Renommer la session", "Nouveau titre :",
				sessionStore.getCurrentSession().getTitle(), value -> {
					if (value.isBlank()) {
						return "Vide !";
					}
					if (value.length() > MAX_TITLE_LENGTH) {
						return "Trop long !";
					}
					return null;
				});
		if (dialog.open() == InputDialog.OK) {
			sessionStore.getCurrentSession().setTitle(dialog.getValue());
			sessionStore.saveCurrentSession();
			refreshItems();
		}
	}

	public void reset() {
		this.combo.setText("Historique");
	}

}
