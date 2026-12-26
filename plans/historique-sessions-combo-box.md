# Plan: Historique de sessions avec Combo box

Persister l'historique de conversation en fichiers JSON (une session par fichier, dans l'emplacement d'état standard du bundle : `<workspace>/.metadata/.plugins/Agentium/sessions/` via `Platform.getStateLocation`) et permettre le rechargement via une simple `Combo` dans la barre d'outils de `ChatView`. La sauvegarde se déclenche à la fin de chaque génération (réception du `DONE` du serveur). Point technique clé : `Message#content` est une `List<Content>` abstraite — il faut un `TypeAdapter` Gson pour la désérialiser.

### Steps

1. Créer `agentium/core/chat/Session.java` : `id` (timestamp `yyyyMMdd-HHmmss`), `title`, `project` (nom du projet au moment de la session, informatif — `Context#getProjectName()`), `createdAt`, `updatedAt`, `List<Message> messages` — annotations `@SerializedName` comme `Message`.
2. Créer un `ContentAdapter extends TypeAdapter<Content>` (dispatch sur le champ `type` → `TextContent`) et un `Gson` dédié (ex. static dans `SessionStore`) capable de (dé)sérialiser `Message` avec `tool_calls`/`tool_call_id` (`Sse.Choice.Delta.ToolCall` est déjà Gson-friendly).
3. Créer `agentium/core/chat/SessionStore.java` : `save(Session)`, `load(String id)`, `list()` (tri décroissant par `updatedAt`, métadonnées seulement) ; dossier de sessions résolu par `Platform.getStateLocation(FrameworkUtil.getBundle(SessionStore.class)).append("sessions").toFile().toPath()` (standard Eclipse : `<workspace>/.metadata/.plugins/Agentium/sessions`), créé via `Files.createDirectories` ; second constructeur acceptant un `Path` injectable pour les tests. Try/catch par fichier corrompu. Aucune purge : l'utilisateur gère lui-même le dossier.
4. Étendre `History` avec `replace(List<Message>)` (vidage + rechargement) ; dans `ChatService`, ajouter `saveCurrentSession()` (titre calculé depuis le premier message user : dernier `TextContent`, sans le préfixe `context:[...]`, tronqué à ~50 caractères ; `project` renseigné depuis le `Context`) et `loadSession(String id)` (appelant aussi `requestBuilder.clear()` pour réinitialiser `previousProject`/`previousFile`).
5. Câbler la sauvegarde en fin de génération dans `ChatView#runChat()` : dans le bloc `finally` (après `onEndWorking()`), appeler `chatService.saveCurrentSession()` si l'historique n'est pas vide — couvre la fin normale (`DONE`) comme les erreurs ; le bouton Stop reste un simple interrupt.
6. Remplacer `btnHistory` par une `Combo` (readonly) dans `ChatView#addButtonsPane`, peuplée via `SessionStore#list()` (format affiché `JJ/MM HH:mm — titre`, éventuellement `[projet]` si multi-projets) — moment du peuplement (ouverture de la vue vs première interaction) à décider à l'écriture ; à la sélection → `chatService.loadSession(id)` + `conversation.clear()` + replay des messages (`user`→`query`, assistant `content`→`content`, skip `tool`/`tool_calls`) via `postMessage`.

### Dépendances et prérequis

- Étape 2 avant 3 (le store dépend de l'adapter Gson).
- Étape 4 avant 5/6 (le câblage UI dépend des méthodes de service).
- Prérequis : `org.eclipse.core.runtime` (`Platform`) et `org.osgi.framework` (`FrameworkUtil`) déjà disponibles via le `Require-Bundle` du `MANIFEST.MF` ; Gson déjà utilisé (`ChatService`, `Conversation`).

### Risques et cas limites

- **Désérialisation de `Content` (classe abstraite)** : Gson échoue sans `TypeAdapter` — risque n°1 ; l'adapter ne gère que `type=text`, toute future variante de `Content` doit y être ajoutée.
- **Sauvegarde en fin de génération** : le `finally` de `runChat()` s'exécute même en cas d'exception (endpoint down) — sauvegarder l'historique tel quel est acceptable (les tours partiels restent visibles au rechargement).
- **`Platform.getStateLocation` hors Eclipse / bundle inconnu** : peut renvoyer `null` ou lever une exception en unit test pur — d'où le `Path` injectable dans `SessionStore` pour tester avec un dossier temporaire ; en runtime plugin, le bundle `Agentium` est toujours installé.
- **Sessions d'un projet devenu introuvable** : le champ `project` est informatif ; le replay est du texte inerte, non bloquant.
- **Sessions partagées entre workspaces** : chaque workspace Eclipse a son propre `.metadata/.plugins/Agentium/` — les sessions ne traversent pas les workspaces (comportement attendu et cohérent).
- **Croissance du dossier `sessions/`** : pas de purge automatique (choix utilisateur) — nettoyage manuel.

### Validation

- Test unitaire `SessionStoreTest` (avec `Path` temporaire injecté) : round-trip save→load d'une session contenant un message user, un assistant avec `tool_calls` et un tool message (vérifie l'adapter `Content`) ; liste triée ; fichier corrompu ignoré sans exception.
- Vérification manuelle : conversation → fin de génération (`DONE`) → la Combo liste la session → rechargement affiche le bon texte et la génération suivante conserve le contexte ; changer de projet → les sessions restent listées.

### Further Considerations

1. Moment de peuplement de la Combo (ouverture de la vue vs première interaction) : à trancher à l'écriture, sans impact sur les autres steps.
2. Afficher le nom du projet dans l'entrée de la Combo (`[Agentium] 12/06 14:32 — titre`) pour distinguer les sessions multi-projets ? Recommandé si tu workes sur plusieurs projets en parallèle.