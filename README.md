# Voyage-AI
AI-Powered Collaborative Group Trip Planner

## Backend: local MySQL setup

The backend requires Java 21, MySQL 8, and the MySQL command-line client. Flyway
creates the schema from versioned migrations on startup; Hibernate validates the
resulting schema and does not update it.

1. Start MySQL and create a database and a dedicated local application user:

   ```sql
   CREATE DATABASE tripsync_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   CREATE USER 'voyage_app'@'localhost' IDENTIFIED BY 'replace-with-a-local-password';
   GRANT ALL PRIVILEGES ON tripsync_db.* TO 'voyage_app'@'localhost';
   ```

2. From the repository root, copy the backend environment template and edit the
   local values:

   ```powershell
   Copy-Item backend\.env.example backend\.env
   ```

   Set `DB_NAME`, `DB_USERNAME`, and `DB_PASSWORD` to the database credentials.
   Set `JWT_SECRET` to a private random value of at least 32 characters. Keep
   `backend\.env` local; it is ignored by Git.

   For AI calls, set `AI_SERVICE_URL` to the FastAPI service URL and set
   `AI_INTERNAL_API_KEY` to the same value as `INTERNAL_API_KEY` in
   `AI Service\.env`. Keep mock fallback disabled for real AI requests; set
   `AI_DEV_MOCK_FALLBACK_ENABLED=true` only when intentionally developing
   without the AI service.

3. Run the backend from its directory so Spring Boot loads `backend\.env`:

   ```powershell
   Set-Location backend
   .\mvnw.cmd spring-boot:run
   ```

   Flyway applies `src/main/resources/db/migration/V1__initial_schema.sql` to
   an empty database. If you have an older database created by Hibernate, back
   it up and use a separate empty database for this initial migration; do not
   drop an existing database or use Flyway baseline without first verifying its
   schema.

4. Run the backend tests from `backend` using the same local MySQL settings:

   ```powershell
   .\mvnw.cmd test
   ```
