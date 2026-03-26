# ssh-orchestrator-server

This project was created using the [Ktor Project Generator](https://start.ktor.io).

Here are some useful links to get you started:

- [Ktor Documentation](https://ktor.io/docs/home.html)
- [Ktor GitHub page](https://github.com/ktorio/ktor)
- The [Ktor Slack chat](https://app.slack.com/client/T09229ZC6/C0A974TJ9). You'll need to [request an invite](https://surveys.jetbrains.com/s3/kotlin-slack-sign-up) to join.

## Features

Here's a list of features included in this project:

| Name                                                                   | Description                                                                        |
| ------------------------------------------------------------------------|------------------------------------------------------------------------------------ |
| [Routing](https://start.ktor.io/p/routing)                             | Provides a structured routing DSL                                                  |
| [kotlinx.serialization](https://start.ktor.io/p/kotlinx-serialization) | Handles JSON serialization using kotlinx.serialization library                     |
| [Content Negotiation](https://start.ktor.io/p/content-negotiation)     | Provides automatic content conversion according to Content-Type and Accept headers |
| [Exposed](https://start.ktor.io/p/exposed)                             | Adds Exposed database to your application                                          |
| [Authentication](https://start.ktor.io/p/auth)                         | Provides extension point for handling the Authorization header                     |
| [Authentication JWT](https://start.ktor.io/p/auth-jwt)                 | Handles JSON Web Token (JWT) bearer authentication scheme                          |

## Building & Running

To build or run the project, use one of the following tasks:

| Task                                    | Description                                                          |
| -----------------------------------------|---------------------------------------------------------------------- |
| `./gradlew test`                        | Run the tests                                                        |
| `./gradlew build`                       | Build everything                                                     |
| `./gradlew buildFatJar`                 | Build an executable JAR of the server with all dependencies included |
| `./gradlew buildImage`                  | Build the docker image to use with the fat JAR                       |
| `./gradlew publishImageToLocalRegistry` | Publish the docker image locally                                     |
| `./gradlew run`                         | Run the server                                                       |
| `./gradlew runDocker`                   | Run using the local docker image                                     |

If the server starts successfully, you'll see the following output:

```
2024-12-04 14:32:45.584 [main] INFO  Application - Application started in 0.303 seconds.
2024-12-04 14:32:45.682 [main] INFO  Application - Responding at http://0.0.0.0:8080
```

## Run Modes and DB URL

This repository provides two helper scripts:

- `./scripts/run-without-docker.sh` - run app on host (no Docker for app)
- `./scripts/run-app-in-docker.sh` - run app inside Docker (via `docker compose`)

Important difference for PostgreSQL host in `.env.production`:

- If app runs on host (`run-without-docker.sh`), and PostgreSQL is also on host:
  - `ORCHESTRATOR_DB_URL=jdbc:postgresql://localhost:5432/ssh_manager_db`
- If app runs in Docker (`run-app-in-docker.sh`), and PostgreSQL is on host:
  - `ORCHESTRATOR_DB_URL=jdbc:postgresql://host.docker.internal:5432/ssh_manager_db`

Why: inside a container, `localhost` points to the container itself, not your host machine.

## Postman Collection

Postman collection file is available at:

- `project_docs/SSH-Orchestrator.postman_collection.json`

Use this file to quickly test API flows without manually creating requests:

- root check (`GET /`)
- admin login and JWT retrieval (`POST /auth/login`)
- server CRUD (`GET/POST/PUT/DELETE /servers...`)
- server health check (`GET /servers/{id}/health`)
- command execution (`POST /servers/{id}/execute`)

The collection includes variables for base URL, admin credentials, JWT token, and server ID.

