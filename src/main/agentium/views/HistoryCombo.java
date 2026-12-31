package agentium.views;

import java.io.IOException;

import org.eclipse.jface.dialogs.InputDialog;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;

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

		Menu menu = new Menu(this.combo);
		MenuItem renameItem = new MenuItem(menu, SWT.PUSH);
		renameItem.setText(Icons.PENCIL + " Renommer");
		renameItem.addSelectionListener(new SelectionAdapter() {
			@Override
			public void widgetSelected(SelectionEvent e) {
				try {
					rename();
				} catch (IOException ex) {
					conversation.postError(ex);
				}
			}
		});
		MenuItem deleteItem = new MenuItem(menu, SWT.PUSH);
		deleteItem.setText(Icons.WASTEBASKET + " Supprimer");
		deleteItem.addSelectionListener(new SelectionAdapter() {
			@Override
			public void widgetSelected(SelectionEvent e) {
				sessionStore.deleteCurrentSession();
				conversation.clear();
				refreshItems();
			}
		});

		this.combo.addMenuDetectListener(event -> {
			Point displayPoint = this.combo.getParent().toControl(event.x, event.y);
			Rectangle bounds = this.combo.getBounds();
			if (bounds.contains(displayPoint)) {
				menu.setLocation(new Point(event.x, event.y));
				menu.setVisible(true);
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
		Session currentSession = sessionStore.getCurrentSession();
		InputDialog dialog = new InputDialog(this.combo.getShell(), "Renommer la session", "Nouveau titre :",
				currentSession.getTitle(), value -> {
					if (value.isBlank()) {
						return "Vide !";
					}
					if (value.length() > MAX_TITLE_LENGTH) {
						return "Trop long !";
					}
					return null;
				});
		if (dialog.open() == InputDialog.OK) {
			currentSession.setTitle(dialog.getValue());
			sessionStore.saveCurrentSession();
			refreshItems();
		}
	}

	public void reset() {
		this.combo.setText("Historique");
	}

}
