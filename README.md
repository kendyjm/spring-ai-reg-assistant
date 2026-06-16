# reg-assistant — Assistant documentaire réglementaire (démo Spring AI)

Démo open-source : **mettre l'IA générative en production dans un contexte bancaire/assurance régulé, sans quitter la JVM.**

Incrément **G1** : squelette Spring Boot 3 / Java 21 + Spring AI, endpoint `POST /chat` adossé à un LLM **Ollama local**. (RAG = G2, packaging K8s = G3 — à venir.)

## Prérequis

- Java 21, Maven 3.8+
- [Ollama](https://ollama.com) installé et lancé
- Le modèle pull localement : `ollama pull llama3.1:8b`

## Lancer

```bash
mvn spring-boot:run
```

L'application démarre sur http://localhost:8080.

## Essayer

```bash
curl -X POST http://localhost:8080/chat \
  -H 'Content-Type: application/json' \
  -d '{"message":"Explique DORA en une phrase"}'
```

Réponse : `{"reply":"..."}`.

## Configuration

| Variable d'env | Défaut | Rôle |
|---|---|---|
| `OLLAMA_BASE_URL` | `http://localhost:11434` | URL du serveur Ollama |
| `OLLAMA_MODEL` | `llama3.1:8b` | Modèle de chat |

## Tester

```bash
mvn test
```

## Architecture (G1)

`ChatController` → `ChatService` (accès LLM **isolé**, prêt pour le swap Ollama ↔ Azure OpenAI en G2) → Spring AI `ChatClient` → Ollama.
