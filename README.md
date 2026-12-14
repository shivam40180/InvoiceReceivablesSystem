# Ledgerly — AI-Powered Invoice & Receivables Management

A full-stack portfolio/demo project using **Java 17, Spring Boot, React, Vite, and MySQL**, with a real OpenAI API integration for AI-assisted receivables workflows.

## Features
- Finance dashboard: invoiced value, outstanding balance, overdue exposure, collection rate, and recent invoices.
- Invoice management: create invoices, search/filter the register, inspect invoice details, and export CSV.
- Customer management: customer records and invoice/receivable summaries.
- Payment recording: validate payment amount against open balance and update invoice state in the demo UI.
- Receivables aging: current, 1–15, 16–30, and 30+ day buckets with suggested follow-up actions.
- AI insights: generate a collection brief, draft a personalized payment reminder, and ask questions about invoice facts using OpenAI through the Spring Boot backend.
- Spring Boot REST API, JPA entities/repositories/services, MySQL schema and analytics SQL examples including CTE/window-function queries.
- Responsive dashboard and realistic sample data for a local demo.

## Requirements
- Java 17 or newer
- Maven 3.9+ (or use the Maven wrapper if you add one locally)
- Node.js 20+ and npm
- MySQL 8+
- An OpenAI API key with available API usage/billing for live AI features

## 1. Configure MySQL
Start MySQL, then create the database and tables by running `database/schema.sql` in MySQL Workbench or the MySQL CLI. The default connection expects database `ledgerly`, user `root`, and an empty password. Set environment variables if your local credentials differ:

```bash
export DB_URL='jdbc:mysql://localhost:3306/ledgerly?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC'
export DB_USERNAME='root'
export DB_PASSWORD='your_mysql_password'
```

## 2. Start the Java Spring Boot backend
Open a terminal in the `backend` folder:

```bash
cd backend
export OPENAI_API_KEY='your_openai_api_key'
# Optional: export OPENAI_MODEL='gpt-4o-mini'
mvn spring-boot:run
```

The API runs at `http://localhost:8080`. Check `http://localhost:8080/api/health` for the health endpoint. Never paste an API key into React code or commit it to Git.

## 3. Start the React frontend
Open a **second terminal** in the `frontend` folder:

```bash
cd frontend
npm install
npm run dev
```

Open the local URL Vite prints (normally `http://localhost:5173`). This is a React + Vite app; **Python is not required**.

## API endpoints
- `GET /api/health`
- `GET /api/dashboard`
- `GET /api/customers` and `POST /api/customers`
- `GET /api/invoices` and `GET /api/invoices/{id}`
- `POST /api/invoices`
- `GET /api/invoices/{id}/payments` and `POST /api/invoices/{id}/payments`
- `GET /api/receivables/aging`
- `POST /api/ai/collection-brief`
- `POST /api/ai/reminder`
- `POST /api/ai/ask`

## AI integration
The AI actions call the local Spring Boot API, which forwards the relevant invoice/customer facts to the configured OpenAI-compatible chat completions endpoint. The key stays on the backend. AI responses are advisory; no email or payment is automatically sent. If the backend or key is unavailable, the AI workspace displays a clear connection/configuration message.

## Demo data vs persisted data — read this before presenting
The React UI currently uses in-memory sample data so the dashboard can be demonstrated immediately. New invoices, payments, and customers created from the UI persist only until the page is refreshed. The Java REST API and JPA/MySQL persistence layer are implemented separately and are not yet wired into every React CRUD workflow. Do not claim the UI and database are fully synchronized. To productionize it, wire all frontend workflows to the REST endpoints and add authentication/authorization, database migrations, integration tests, audit logs, and payment concurrency safeguards.

## Project layout
- `frontend/src/` — React interface and styles
- `frontend/package.json`, `frontend/vite.config.js` — Vite setup
- `backend/` — Spring Boot REST API, services, entities and repositories
- `database/schema.sql` — MySQL schema and sample data
- `database/analytics.sql` — reporting examples including CTEs and window functions
- `docs/INTERVIEW_NOTES.md` — demo walkthrough and honest architecture notes
