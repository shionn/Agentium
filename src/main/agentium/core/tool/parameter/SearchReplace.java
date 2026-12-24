package agentium.core.tool.parameter;

public class SearchReplace {
	private String search;
	private String replace;

	private int startSearchMatch;

	public SearchReplace(String search, String replace) {
		this.search = search;
		this.replace = replace;
	}

	public void setSearch(String search) {
		this.search = search;
	}

	public String getSearch() {
		return search;
	}

	public void setReplace(String replace) {
		this.replace = replace;
	}

	public String getReplace() {
		return replace;
	}

	public void setStartSearchMatch(int startSearchMatch) {
		this.startSearchMatch = startSearchMatch;
	}

	public int getStartSearchMatch() {
		return startSearchMatch;
	}

	public String[] getSearchLines() {
		return search.replace("\r\n", "\n").split("\n", -1);
	}

	public String[] getReplaceLines() {
		return replace.replace("\r\n", "\n").split("\n", -1);
	}

	public int getEndSearchMatch() {
		return startSearchMatch + getSearchLines().length;
	}
}
