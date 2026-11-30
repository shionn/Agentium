# TODO — Agentium

## Améliorations futures

- **Coffre-fort de secrets** : la clé API est stockée en clair dans les préférences Eclipse (`agentium.apiKey`). Prévoir un mécanisme d'authentification chiffré (e.g. chiffrement par mot de passe maître, ou coffre KCS) pour ne pas exposer la clé au store de préférences lisible.
