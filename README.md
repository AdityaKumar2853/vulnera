# Vulnera

**Vulnera** is a developer-focused Static Application Security Testing (SAST) platform for Java projects. It combines a Java AST-based scanning engine with a web interface for managing codebases, reviewing findings, inspecting affected source, and generating security reports.

> **Project status:** This repository contains the application source code. It is not currently presented as a hosted production service; run it locally using the instructions below.

## Features

- **Java source analysis:** Parses Java source files with JavaParser and applies a set of pluggable visitor-based rules.
- **Security rule findings:** Reports potential issues with severity, rule identifiers, source file and line information, remediation guidance, and OWASP/CWE mappings.
- **Project onboarding:** Create projects and provide source code through a local directory, a Git repository URL, or a ZIP upload.
- **Scan history:** Store scan runs and findings, review previous results, and compare a project's latest scan with an earlier run in generated reports.
- **Source inspection:** Open the affected source file in an embedded Monaco editor.
- **AI-assisted explanations:** Request structured explanations, risk context, remediation suggestions, secure examples, and reproduction guidance using the configured AI provider. A local mock advisor is also included.
- **Report generation:** Export scan results as PDF, HTML, CSV, or JSON.
- **Authentication:** User registration and login with JWT access and refresh tokens; passwords are encoded with BCrypt.
- **API documentation:** OpenAPI/Swagger UI is available from the backend.

## Technology stack

| Area | Technologies |
|---|---|
| Backend | Java 21, Spring Boot 3.3.2, Spring Security, Spring Data JPA, Gradle |
| Static analysis | JavaParser AST, pluggable Java visitor rules |
| Frontend | React 19, TypeScript, Vite, Tailwind CSS |
| UI and visualization | Monaco Editor, React Flow, Chart.js, Lucide |
| Authentication | JWT, BCrypt |
| Database | H2 for the development profile; PostgreSQL for the production profile |
| AI integrations | Google Gemini, OpenAI, local mock advisor |
| Reports | OpenPDF, HTML, CSV, JSON |
| Containers | Docker, Docker Compose |
| Tests | JUnit 5, Spring Boot Test, Mockito |

## How it works

1. Create a project in the Vulnera interface.
2. Register a local source directory, clone a Git repository, or upload a ZIP archive.
3. Start a scan. The backend walks the project directory, selects Java source files, parses them into ASTs, and runs the registered rules.
4. Review findings by severity and inspect the reported file and line in the source viewer.
5. Open the AI Advisor for an explanation and suggested remediation, if an AI provider is configured.
6. Download a report in PDF, HTML, CSV, or JSON format.

The current scanner analyses **Java source files**. It is a rule-based static analysis tool and reports potential findings; results should be reviewed by a developer and are not a guarantee that a vulnerability is exploitable or that a codebase is secure.

## Current detection rules

The repository currently includes these Java AST rules:

| Rule ID | Detection | Severity | CWE |
|---|---|---:|---|
| `OWASP-SQLI-01` | Dynamic SQL passed to execution methods | High | CWE-89 |
| `OWASP-COMMAND-01` | Dynamic command execution parameters | Critical | CWE-78 |
| `OWASP-PATH-02` | Dynamic file paths / potential path traversal | Medium | CWE-22 |
| `OWASP-SECRETS-04` | Plain-text string literals in secret-like variables | High | CWE-798 |
| `OWASP-CRYPTO-05` | Selected weak cryptographic algorithms | High | CWE-327 |
| `OWASP-RANDOM-06` | Instantiation of `java.util.Random` | Medium | CWE-338 |
| `OWASP-XXE-03` | XML parser factory setup without detected hardening | High | CWE-611 |
| `OWASP-XMLI-01` | Dynamic concatenation into XML-like strings | Medium | CWE-91 |
| `OWASP-DESERIALIZATION-07` | `readObject()` without a detected serialization filter in the enclosing method | Critical | CWE-502 |

These checks are syntactic heuristics over Java ASTs. They can produce false positives and false negatives; for example, a rule may not fully resolve data flow, runtime configuration, or whether a value is attacker-controlled.

## Architecture

```mermaid
flowchart TD
    UI[React + TypeScript UI] --> API[Spring Boot REST API]
    API --> AUTH[JWT Authentication]
    API --> PROJECT[Project Management]
    API --> SCAN[Scan Service]
    PROJECT --> SOURCE[Local / Git / ZIP Source]
    SCAN --> ENGINE[JavaParser Scanner Engine]
    ENGINE --> RULES[Pluggable AST Rules]
    SCAN --> DB[(H2 / PostgreSQL)]
    API --> AI[AI Advisor: Gemini / OpenAI / Mock]
    API --> REPORT[Report Generator]
    REPORT --> EXPORT[PDF / HTML / CSV / JSON]
```

## Prerequisites

- JDK 21
- Node.js and npm (for the frontend)
- Git (for the Git repository import feature)
- Docker and Docker Compose (optional, for the containerized setup)
- A Gemini or OpenAI API key (optional; the mock advisor can be used instead)

## Run locally

### 1. Clone the repository

```bash
git clone https://github.com/AdityaKumar2853/vulnera.git
cd vulnera
```

### 2. Start the backend

The default Spring profile is `dev`, which uses a file-backed H2 database.

Set a private JWT signing secret before starting the application. For example, in PowerShell:

```powershell
$env:VULNERA_JWT_SECRET = "replace-with-a-long-random-secret"
$env:VULNERA_AI_PROVIDER = "MOCK"
./gradlew.bat bootRun
```

On macOS/Linux:

```bash
export VULNERA_JWT_SECRET="replace-with-a-long-random-secret"
export VULNERA_AI_PROVIDER="MOCK"
./gradlew bootRun
```

The backend listens on [http://localhost:8080](http://localhost:8080).

To use Gemini instead of the mock advisor, set `VULNERA_AI_PROVIDER=GEMINI` and provide `VULNERA_GEMINI_KEY`. The model can be overridden with `VULNERA_GEMINI_MODEL`.

The code also contains an OpenAI provider. Select it with `VULNERA_AI_PROVIDER=OPENAI` and configure `vulnera.ai.openai.key` through the corresponding Spring property/environment configuration.

### 3. Start the frontend

Open a second terminal:

```bash
cd frontend
npm install
npm run dev
```

Open [http://localhost:5173](http://localhost:5173). The Vite development server proxies `/api` requests to the backend at `http://localhost:8080`.

Useful frontend commands:

```bash
npm run build
npm run lint
```

### 4. Run backend tests

From the repository root:

```bash
./gradlew test
```

On Windows, use `./gradlew.bat test`.

## Run with Docker Compose

The repository includes a Dockerfile for the backend and a Compose configuration for the backend plus PostgreSQL.

```bash
docker compose up --build
```

The backend is exposed on port `8080` and PostgreSQL on port `5432`. The Compose file currently contains simple local-development database credentials. **Change the database username/password and JWT signing secret before using this configuration outside a local, isolated development environment.** Do not expose the default configuration to the public internet.

To stop the services:

```bash
docker compose down
```

To also remove the named PostgreSQL data volume:

```bash
docker compose down -v
```

## API documentation

With the backend running, open:

- Swagger UI: [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)
- OpenAPI JSON: [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)

The API includes authentication routes under `/api/auth`, project management routes under `/api/projects`, and scan/report routes under `/api/scans`. Most application endpoints require a bearer access token.

## Configuration

The application reads configuration from Spring profiles and environment variables. Common settings include:

| Setting | Purpose |
|---|---|
| `VULNERA_JWT_SECRET` | JWT signing secret |
| `VULNERA_PROJECTS_DIR` | Directory used for cloned and uploaded project sources |
| `VULNERA_AI_PROVIDER` | AI provider: `GEMINI`, `OPENAI`, or `MOCK` |
| `VULNERA_GEMINI_KEY` | Gemini API key |
| `VULNERA_GEMINI_MODEL` | Gemini model name |
| `DB_HOST`, `DB_PORT`, `DB_NAME` | PostgreSQL connection settings in the production profile |
| `DB_USER`, `DB_PASSWORD` | PostgreSQL credentials in the production profile |

Never commit real API keys, database credentials, signing secrets, user data, or generated database files.

## Project structure

```text
vulnera/
├── frontend/                 # React + TypeScript + Vite application
│   └── src/
│       ├── components/       # Shared UI components
│       ├── context/          # Authentication context
│       ├── pages/            # Dashboard, projects, scan history, settings
│       └── services/         # API client
├── src/main/java/com/vulnera/
│   ├── backend/
│   │   ├── config/           # Spring, security, AI and API configuration
│   │   ├── controller/       # REST controllers
│   │   ├── dto/              # Request and response DTOs
│   │   ├── entity/           # JPA entities
│   │   ├── repository/       # Spring Data repositories
│   │   ├── security/         # JWT authentication components
│   │   └── service/          # Application services
│   └── scanner/
│       ├── impl/             # JavaParser scanner engine
│       ├── model/            # Scanner finding model
│       └── rule/             # Pluggable AST rules
├── src/main/resources/       # Spring configuration and rule registration
├── src/test/                 # Backend and scanner tests
├── Dockerfile
├── docker-compose.yml
└── build.gradle.kts
```

## Limitations and security notes

- The scanner currently targets Java source code; it is not a general-purpose multi-language SAST engine.
- AST pattern matching is not equivalent to full interprocedural data-flow or taint analysis. Findings require manual validation.
- AI explanations are advisory and should not replace security review or testing.
- Scanning a project requires the source directory to be accessible to the backend process.
- Do not scan untrusted repositories on a machine or environment containing sensitive credentials unless you have isolated the scanner appropriately.
- Configure unique secrets and non-default database credentials before any deployment.

## License

No license has been added to this repository yet. Unless a license is added, the source is not granted the standard permissions associated with an open-source license.
