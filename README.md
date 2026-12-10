# KnowledgeBase AI — backend starter

A step-by-step Java/Spring Boot learning project for document management and retrieval-augmented question answering (RAG).

## Current milestone

- Spring Boot REST API
- PostgreSQL running through Docker Compose
- JPA/Hibernate configured (schema changes will be managed with migrations in a later step)
- Actuator health endpoint
- A first `GET /api/v1/ping` endpoint

## Technology choices

- Java 21
- Spring Boot 4.2.0
- Maven
- Spring MVC, Spring Data JPA, Bean Validation, Actuator
- PostgreSQL 17 with the pgvector extension available for a later RAG milestone

## Prerequisites

Install:

1. JDK 21
2. Docker Desktop (or Docker Engine with the Compose plugin)
3. IntelliJ IDEA, Eclipse, or another Java IDE
4. Maven 3.6.3+ if you want to run Maven from a terminal. IntelliJ can also import and run a Maven project.

Verify Java and Maven:

```bash
java -version
mvn -version
```

## Run PostgreSQL

From the project root:

```bash
docker compose up -d
```

Check the container:

```bash
docker compose ps
```

The database is available locally at `localhost:5432`.

Development-only database credentials:

- Database: `knowledgebase`
- Username: `knowledgebase`
- Password: `knowledgebase`

Do not reuse these credentials in a deployed environment.

## Run the Spring Boot application

```bash
mvn spring-boot:run
```

Or import the folder as a Maven project in your IDE and run `KnowledgebaseAiApplication`.

## Try the endpoints

```bash
curl http://localhost:8080/api/v1/ping
curl http://localhost:8080/actuator/health
```

Expected ping response:

```json
{"message":"KnowledgeBase AI API is running"}
```

The Actuator health response should show the application and PostgreSQL database as `UP` while both are running.

## Stop PostgreSQL

```bash
docker compose down
```

This keeps the named database volume. To delete the local database data as well, use `docker compose down -v` (destructive).

## Next milestones

1. Create the `Document` domain model and database migration.
2. Implement document metadata CRUD endpoints.
3. Add PDF upload and text extraction.
4. Add Spring AI, embeddings, and PGVector retrieval.
5. Add authentication, authorization, conversation history, and citations.
