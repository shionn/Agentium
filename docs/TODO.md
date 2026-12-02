# TODO — Agentium

## Améliorations futures

- **Coffre-fort de secrets** : la clé API est stockée en clair dans les préférences Eclipse (`agentium.apiKey`). Prévoir un mécanisme d'authentification chiffré (e.g. chiffrement par mot de passe maître, ou coffre KCS) pour ne pas exposer la clé au store de préférences lisible.
- enlever la temperature dans LlmClient. Je ne pense paas que le serveur la gere en entrée ou alors a confirmer et si le serveur le alors le rendre configruable 

- erreur en cas de mauvaise api-key.