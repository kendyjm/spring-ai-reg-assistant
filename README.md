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

## RAG — questions sur de la doc réglementaire (G2a)

Endpoint **`POST /ask`** : répond à une question en s'appuyant sur un corpus réglementaire (bundlé : `src/main/resources/corpus/`, démarre avec une synthèse **DORA**), via **RAG** sur **Redis** comme base vectorielle.

### Prérequis supplémentaires
- **Redis Stack** (base vectorielle) : `docker run -d -p 6379:6379 redis/redis-stack`
- **Modèle d'embeddings** Ollama : `ollama pull nomic-embed-text`

Au démarrage, le corpus est **ingéré automatiquement** s'il ne l'est pas déjà (idempotent). Pour désactiver : `RAG_INGEST=false`.

### Essayer le RAG
```bash
curl -X POST http://localhost:8080/ask \
  -H 'Content-Type: application/json' \
  -d '{"question":"Quel est l'objectif de DORA et depuis quand s'applique-t-il ?"}'
```
Réponse : `{"answer":"...", "sources":[{"source":"dora.md","snippet":"..."}]}`.

### Config RAG
| Variable d'env | Défaut | Rôle |
|---|---|---|
| `OLLAMA_EMBED_MODEL` | `nomic-embed-text` | Modèle d'embeddings |
| `REDIS_*` | `localhost:6379` | Connexion Redis (vector store) |
| `RAG_INGEST` | `true` | Ingestion du corpus au démarrage |

## Architecture

- **Chat (G1)** : `ChatController` → `ChatService` → Spring AI `ChatClient` → Ollama.
- **RAG (G2a)** : `RagController` → `RagService` (recherche de similarité dans `VectorStore` Redis + réponse ancrée + sources) ; `IngestionService` + `StartupIngestionRunner` peuplent l'index.
- Accès LLM/embeddings **provider-agnostique** (interfaces Spring AI) → swap Ollama ↔ Azure OpenAI prévu en G2b.
