# Agentium — Copilot instructions

Guide opérationnel rapide. Complète `AGENTS.md` (racine) et `.agentium/AGENTS.md` (injecté dans les prompts) sans les dupliquer.

## Layout

```
src/main/agentium/
	Activator.java              point d'entrée du plugin
	core/
		chat/       ChatService (streaming SSE + boucle tool-calls), History
		client/     LlmClient, HttpUrlConnectionBuilder
		config/     Settings (lit le ScopedPreferenceStore à chaque getter)
		context/    Context (projet/fichier actif)
		mode/       Mode (Ask | Plan | Agent) + filtrage des outils
		model/      request/ (Request, Message, Content, builder/RequestBuilder) et response/
		prompt/     PromptReader (charge META-INF/<mode>.<system|user>.prompt.md)
		tool/       ITool, enum Tool, un fichier *Tool.java par outil, file/, jdt/, parameter/
	preferences/    page de préférences, constantes, initializer
	views/          ChatView, conversation/, Icons
src/test/agentium/             tests (JUnit 5)
META-INF/                      prompts par mode + assets UI (chat.html, hljs, markdown-it)
```

`build.properties` : `source.. = src/main/`, `output.. = bin/main/`.

## Ajouter un outil

1. Créer `src/main/agentium/core/tool/<Name>Tool.java` implémentant `ITool` :
   - `doTooling(Map<String,Object>)` — retourne un `String` lisible par le LLM ;
   - `getDescription()` — en anglais, orientée usage ;
   - `getParameters()` / `getRequiredParameters()` — via `Parameter.builder()` et `ParameterReader` ;
   - `getModes()` — `Mode.Agent` pour toute écriture, `Mode.Ask`/`Mode.Plan` en lecture seule.
2. Enregistrer la constante dans l'enum `Tool` (`<Name>(new <Name>Tool())`). Le nom exposé au LLM est le simple nom de classe moins le suffixe `Tool`.
3. Ajouter un test dans `src/test/agentium/core/tool/`. `ToolTest` vérifie déjà que chaque paramètre requis figure dans `getParameters()` — ne pas le casser.

## Invariants à ne pas casser

- Aucun outil d'écriture ne doit être visible en Ask/Plan : le filtrage passe par `Mode.getTools()` et la garde dans `ChatService.callTool`.
- Chemins toujours workspace-relatifs (`/Agentium/src/...`), jamais `/home/...`.
- `Settings` n'a ni setter ni cache : chaque getter relit le store avec une valeur par défaut en dur.
- Indentation par tabulations ; `eclipseWriteFile` ne reformate pas.
- Code, identifiants et messages de commit en anglais ; échanges avec l'utilisateur en français.

## Validation

- Build : `eclipseBuildProject`, puis `eclipseReadProjectProblems`.
- Tests : `eclipseRunJavaTests projectName=Agentium usePluginTest=false errorCount=20`.
- Après une écriture via outil Eclipse : `eclipseRefreshProject` avant toute vérification shell.