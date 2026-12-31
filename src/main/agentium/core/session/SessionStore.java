package agentium.core.session;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.text.SimpleDateFormat;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.eclipse.core.runtime.Platform;
import org.eclipse.e4.core.di.annotations.Creatable;
import org.osgi.framework.FrameworkUtil;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import agentium.core.context.Context;
import jakarta.annotation.PostConstruct;
import jakarta.inject.Singleton;

@Creatable
@Singleton
public class SessionStore {

	private static final String DATE_FORMAT = "yyyy-MM-dd-HH-mm-ss";
	private Session session;
	private Set<Session> sessions = new HashSet<Session>();

	@PostConstruct
	public void init() throws IOException {
		File folder = Platform.getStateLocation(FrameworkUtil.getBundle(getClass())).append("sessions").toFile();
		if (folder.exists()) {
			for (File file : folder
					.listFiles((@SuppressWarnings("unused") File dir, String name) -> name.endsWith(".json"))) {
				try (FileReader fr = new FileReader(file)) {
					sessions.add(new Gson().fromJson(fr, Session.class));
				}
			}
		}
	}

	public boolean isSessionOpen() {
		return session != null;
	}

	public Session createNewSession() {
		session = null;
		return getCurrentSession();
	}

	public Session getCurrentSession() {
		if (session == null) {
			session = new Session();
			session.setProject(Context.getInstance().getProjectName());
		}
		return session;
	}

	public List<Session> listLastSession(int size) {
		return sessions.stream().sorted(Comparator.comparing(Session::getUpdateDate).reversed()).limit(size).toList();
	}

	public void saveCurrentSession() throws IOException {
		if (session != null) {
			sessions.add(session);
			Path file = retrievePath(
					new SimpleDateFormat(DATE_FORMAT).format(session.getCreateDate()) + ".json");
			String json = new GsonBuilder().setPrettyPrinting().create().toJson(session);
			Files.createDirectories(file.getParent());
			Files
					.writeString(file, json, StandardCharsets.UTF_8, StandardOpenOption.CREATE,
							StandardOpenOption.TRUNCATE_EXISTING);
		}
	}

	private Path retrievePath(String fileName) {
		return Platform
				.getStateLocation(FrameworkUtil.getBundle(getClass()))
				.append("sessions")
				.append(fileName)
				.toFile()
				.toPath();
	}

	public void load(Session session) {
		this.session = session;
	}

	public void deleteCurrentSession() {
		if (session != null) {
			Path original = retrievePath(
					new SimpleDateFormat(DATE_FORMAT).format(session.getCreateDate()) + ".json");
			Path destination = retrievePath(
					new SimpleDateFormat(DATE_FORMAT).format(session.getCreateDate()) + ".backup");
			original.toFile().renameTo(destination.toFile());
			sessions.remove(session);
			session = null;
		}
	}

}
