package agentium.views;

import org.eclipse.swt.SWT;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;

import agentium.core.chat.ChatService;
import agentium.core.session.Session;
import agentium.core.session.SessionStore;
import agentium.views.conversation.Conversation;

public class HistoryCombo {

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
				if (index >= 0 && index < 20) {
					Session session = sessionStore.listLastSession(20).get(index);
					chatService.loadSession(session);
					conversation.replay(session.messages());
				}
			}
		});

		refreshItems();
	}

	public void refreshItems() {
		Display.getDefault().syncExec(() -> {
			this.combo
					.setItems(sessionStore
					.listLastSession(20)
					.stream()
					.map(Session::getDisplayName)
					.toArray(size -> new String[size]));
		});
	}

}
