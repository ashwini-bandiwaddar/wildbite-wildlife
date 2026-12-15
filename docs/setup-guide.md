# Local Setup & Testing Guide

## Prerequisites

- **Java Development Kit (JDK) 17**
- **Apache Maven 3.8+** (or cached Maven binary)
- **MySQL 8.0+** running on `localhost:3306`

## 1. MySQL Database Setup

1. Ensure MySQL is running on port `3306`.
2. Initialize the database schema and reference data:
   ```powershell
   mysql -u root -p < e:\wildbite-wildlife\database\schema.sql
   mysql -u root -p < e:\wildbite-wildlife\database\seed.sql
   ```
   *(Spring Boot JPA `ddl-auto=update` and `DataInitializer` also keep tables and starter catalog data populated automatically on first launch.)*

## 2. Environment Variables & Secure Default Admin Setup

Never commit passwords to `application.properties`. Set your MySQL password and optional initial admin password in PowerShell before starting the backend:

```powershell
$env:DB_PASSWORD = "your_mysql_root_password"
$env:WILDBITE_ADMIN_PASSWORD = "ChooseAStrongAdminPassword!"
```

- `DB_USERNAME` defaults to `root` (`spring.datasource.username=${DB_USERNAME:root}`).
- If `WILDBITE_ADMIN_PASSWORD` is omitted on first startup, `DataInitializer` generates a one-time random password for `admin@wildbite.com` and prints it to the Spring Boot startup logs.

## 3. Run the Backend (Java 17 + Maven)

```powershell
cd e:\wildbite-wildlife\backend
mvn spring-boot:run
```

Verify API & MySQL connectivity:
- `GET http://localhost:8080/api/health`

## 4. Run the Frontend (HTML / CSS / JS)

Serve `frontend/` with a local HTTP server:

```powershell
cd e:\wildbite-wildlife\frontend
python -m http.server 5500
```

Then open `http://localhost:5500` in your browser (or use VS Code Live Server).

## 5. Run Automated Tests

```powershell
cd e:\wildbite-wildlife\backend
mvn test
```
