# Interview demo notes — Ledgerly

## 60-second project introduction
“Ledgerly is an invoice and receivables management application built with React, Java Spring Boot and MySQL. It helps a business track invoices, customers, incoming payments and overdue balances. The dashboard surfaces outstanding and overdue exposure, and the receivables view groups open balances by aging. I also integrated AI through a Spring Boot service to generate a collection brief, draft payment reminders and answer questions about invoice facts. The API key stays on the server rather than in the frontend.”

## Architecture
- **Frontend:** React + Vite (`frontend/src/main.jsx`), responsive UI, demo state for quick walkthroughs.
- **Backend:** Java 17 + Spring Boot REST API, JPA entities/repositories, service layer and validation.
- **Database:** MySQL schema for customers, invoices and payments; SQL examples demonstrate joins, CTEs, window functions and transaction concepts.
- **AI:** React sends a user-triggered request to `/api/ai/...`; Spring Boot uses the configured OpenAI-compatible chat completions API and returns generated text.

## Suggested demo sequence
1. Start the React app and point out total invoiced, outstanding balance, overdue exposure and collection rate.
2. Open Invoices; search/filter records and inspect invoice details.
3. Create an invoice and show the updated demo register.
4. Record a payment and show the balance/status changing.
5. Open Receivables and explain aging buckets and follow-up priority.
6. Open AI insights and generate a collection brief or reminder. This needs a running backend and a valid `OPENAI_API_KEY`.

## Be precise about current limitations
- React demo records are held in page memory and reset on refresh; they are not yet wired to the MySQL CRUD endpoints. The Spring Boot CRUD API and persistence layer exist separately. Do not claim all frontend actions persist to MySQL.
- Live AI requests require internet access, an API key and available provider usage/billing. If unavailable, the UI displays an error rather than pretending to generate an AI answer.
- This is a portfolio demo, not production-ready financial software. Production work would include authentication/authorization, wiring all UI CRUD operations to the API, integration tests, database migrations, audit logs, rate limiting and concurrency-safe payment handling.

## If asked what makes it AI-powered
“The AI feature is not a hard-coded rule label. The backend sends the invoice facts selected in the UI to an actual configured language-model API. The model generates collection recommendations, reminder drafts or an answer to a question. The output is advisory and reviewed by the user; the system does not automatically email customers or execute payments.”
