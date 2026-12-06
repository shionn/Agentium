package agentium.core.model.response.sse;

import java.io.IOException;

import org.eclipse.e4.core.di.annotations.Creatable;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;


@Creatable
public class SseParser {

	private final Gson gson = new GsonBuilder().setStrictness(com.google.gson.Strictness.STRICT).create();

	public Sse parse(String data) throws IOException {
		Sse sse;
		if (data.startsWith("data:")) {
			data = data.substring(5).trim();
			if (data.isEmpty() || "[DONE]".equals(data)) {
				sse = new Sse();
				sse.setDone(true);
			} else {
				try {
					sse = gson.fromJson(data, Sse.class);
				} catch (JsonSyntaxException e) {
					throw new IOException("Can not read <" + data + ">", e);
				}
			}
		} else {
			throw new IOException("invalide data <" + data + ">");
		}
		return sse;
	}


}
