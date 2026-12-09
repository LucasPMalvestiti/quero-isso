# QueroIsso

QueroIsso is a demand-driven marketplace where consumers publish purchase intentions and merchants respond with personalized offers. The product scope and open decisions are recorded in [PRODUCT.md](PRODUCT.md).

## Requirements

- JDK 21
- Docker Desktop with Linux containers

The Maven Wrapper is included; a global Maven installation is not required.

## Local development

Run these commands from the repository root:

1. Copy `.env.example` to `.env` and replace `POSTGRES_PASSWORD` with a unique local password. `.env` is ignored by Git.
2. Start PostgreSQL: `docker compose up -d db`.
3. Check its health: `docker compose ps`.
4. Start the application on Windows: `.\mvnw.cmd spring-boot:run`.

Spring Boot imports the local `.env` when started from the repository root. Operating system environment variables can override its values. The database is published only on `127.0.0.1`; set `POSTGRES_PORT` in `.env` if port 5432 is occupied.

To stop PostgreSQL, run `docker compose down`. Its data remains in the named volume.

## Current status

This repository contains the generated Spring Boot application and local database configuration. Business endpoints and schema migrations have not been implemented yet.
