package agentium.core.chat;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.google.gson.Gson;

public class ChatServiceTest {

	@Test()
	public void testParseBadParameter() {
		@SuppressWarnings("unchecked")
		Map<String, Object> parameters = new Gson()
				.fromJson(
						"{\"project\":\"Agentium\",\"target\":\"agentium.core.tool.SearchFilesTool\"}{\"query\":\"SearchFilesTool\",\"path\":\"/Agentium\"}",
						HashMap.class);

	}

}
