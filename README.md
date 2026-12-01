# GridGuard AI – Smart Grid Cybersecurity System with AI Chatbot (Pure Java)

AI-powered smart grid threat detection built entirely in Java: Spring Boot, Weka J48 Decision Tree,
MySQL, role-based security, a live dashboard and an AI chatbot grounded in your alert data.

## Features
- **Threat detection**: Weka J48 decision tree classifies telemetry as NORMAL, DOS, FDI (false data injection) or UNAUTHORIZED. Trained at startup; 10-fold CV accuracy shown on the dashboard.
- **Live monitoring**: a simulator feeds 20 grid nodes every 3 s; the dashboard (Chart.js) auto-refreshes.
- **Alert management**: alerts saved to MySQL with severity and status (OPEN / INVESTIGATING / RESOLVED).
- **RBAC** (Spring Security + BCrypt): ADMIN (everything), ANALYST (alerts + chatbot), OPERATOR (monitoring + attack simulation).
- **AI chatbot**: sends your question plus live MySQL alert context to the Claude API via `java.net.http.HttpClient`. With no API key it uses a built-in rule-based assistant.

## Requirements
- JDK 17+, Maven 3.8+, MySQL 8 running locally

## Run
1. Start MySQL. The database `gridguard` is created automatically (or run `database/schema.sql`).
2. Edit DB credentials in `src/main/resources/application.properties` (defaults: root / root), or set `DB_USER`, `DB_PASS`, `DB_URL`.
3. (Optional) enable the LLM chatbot:
   - Linux/Mac: `export ANTHROPIC_API_KEY=your_key`
   - Windows: `set ANTHROPIC_API_KEY=your_key`
4. Run: `mvn spring-boot:run`
5. Open http://localhost:8080

## Demo logins
| Role | Username | Password |
|---|---|---|
| Admin | admin | admin123 |
| Analyst | analyst | analyst123 |
| Operator | operator | operator123 |

## Try the chatbot
- "Show critical alerts"
- "Why was node 14 flagged?"
- "How do I mitigate a false data injection attack?"
- "Give me a summary"

## Project structure
```
src/main/java/com/gridguard
├── GridGuardApplication.java
├── ml/          TrafficGenerator, ThreatDetectionService (Weka J48), Prediction
├── model/       AppUser, Alert (JPA entities)
├── repository/  Spring Data JPA repositories
├── security/    SecurityConfig, CustomUserDetailsService, DataInitializer
├── service/     AlertService, TrafficSimulator, ChatbotService
└── controller/  ApiController (REST API)
src/main/resources
├── application.properties
└── static/      login.html, dashboard.html, css/, js/
database/schema.sql
```

## Using a real dataset (NSL-KDD / CICIDS)
In `ThreatDetectionService.train()`, load your CSV with Weka (`ConverterUtils.DataSource.read("data.csv")`),
call `data.setClassIndex(data.numAttributes() - 1)`, and update feature extraction to match.

## Notes
- CSRF is disabled for demo simplicity; enable it and use HTTPS for production.
- Change the default passwords before any real deployment.
