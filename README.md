# Scholarship Finder (DBMS mini project)

HTML, CSS and vanilla JavaScript · Java 17 and Spring Boot 4.1 · MySQL 8.4 · Maven

> **Status:** Backend compiled (`mvn clean test`, 4/4 unit tests passing), started on `http://localhost:8080`, and verified end-to-end against local MySQL `scholarship_finder_db` (see "What has been tested").

## 1. Required software
| Software | Get it from |
|---|---|
| JDK 17 or newer | adoptium.net |
| Apache Maven 3.6.3 or newer | maven.apache.org (add its `bin` folder to PATH) |
| MySQL Community Server 8.4 LTS | dev.mysql.com/downloads |
| MySQL Workbench | dev.mysql.com/downloads |
| Git, Postman | git-scm.com, postman.com |

Check in a terminal (Command Prompt, PowerShell or Terminal):

    java -version
    mvn -v
    git --version

## 2. Install MySQL
Run the MySQL Server installer, keep port **3306**, and set a root password you will remember. Make sure the server is started as a service. Then install Workbench.

## 3. Create a connection in Workbench
Workbench > **+** next to "MySQL Connections". Name: `local`, Host: `127.0.0.1`, Port: `3306`, User: `root`. Click **Test Connection**, then OK.

## 4. Create the database and objects
In Workbench open and execute these scripts in order (**File > Open SQL Script...** then click the lightning button):
1. [database/schema.sql](database/schema.sql) — creates `scholarship_finder_db`, all 8 tables, keys, constraints, and indexes.
2. [database/triggers.sql](database/triggers.sql) — creates the 3 audit triggers on `scholarships`.
3. [database/views.sql](database/views.sql) — creates `scholarship_summary_view` and `student_saved_scholarships_view`.
4. [database/procedures.sql](database/procedures.sql) — creates `sp_scholarships_by_level` and `sp_student_saved_scholarships`.

Then run this in a new query tab if you have not already created the app user, choosing your own password:

    CREATE USER 'scholarship_finder_app'@'localhost' IDENTIFIED BY 'choose-your-own-password';
    GRANT SELECT, INSERT, UPDATE, DELETE ON scholarship_finder_db.* TO 'scholarship_finder_app'@'localhost';

## 5. Add the starting data
Open and run `database/sample_data.sql`. You should see 2 rows.

## 6. Configure and run
In the `scholarship-finder` folder, copy `.env.example` to `.env`:

    copy .env.example .env        (Windows)
    cp .env.example .env          (macOS / Linux)

Put the password from step 4 after `DB_PASSWORD=`. In `.env`, write a backslash as `\\`.
You can set real environment variables with the same names instead.

Start the backend:

    cd backend
    mvn spring-boot:run

The first run downloads libraries and needs internet. Run the unit tests with `mvn test`.

## 7. Open the frontend
There is no separate frontend server. Open **http://localhost:8080**.
Do not double-click the HTML files. After editing a file in `frontend/`, restart the backend.

## 8. Create an admin account
1. Register on the website with your `@gmail.com` address.
2. In Workbench:

        USE scholarship_finder_db;
        UPDATE users SET role = 'ADMIN' WHERE email = 'your.name@gmail.com';

3. Log in (log in again if you were already logged in).

Use a second account to test the student features.

## 9. Google Sign-In (optional)
1. Go to console.cloud.google.com and create a project.
2. **Google Auth Platform > Branding**: enter an app name and your email.
3. **Audience**: External. While in testing, add your Gmail address as a test user.
4. **Clients > Create client > Web application**.
5. Authorised redirect URI: `http://localhost:8080/login/oauth2/code/google`
6. Put the client ID and secret in `.env` as `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET`, then restart.

Only verified `@gmail.com` accounts are accepted. If an account with that email already has a password, Google sign-in links it and removes the password; use "Forgot password" to set a new one.

## 10. Gmail SMTP (optional)
1. Turn on 2-Step Verification in your Google Account.
2. Create an **App password** (myaccount.google.com/apppasswords).
3. Set `MAIL_USERNAME` to your Gmail address and `MAIL_APP_PASSWORD` to the 16 characters without spaces. Restart.

Reminders go out daily at 09:00 (only while the backend is running), about 7 days and 1 day before a saved deadline. Each one is recorded in `notifications`, so it is not sent twice. A failed send is retried on the next run. A row left as `PENDING` means the app stopped mid-send; delete it to retry.

To demonstrate without waiting: as admin add a clearly labelled test scholarship closing in 5 days, save it as a student, then press **Send due reminders** on the admin dashboard.

Without email, set `LOG_RESET_LINK=true` to print password reset links in the console (local demo only).

## 11. Test CRUD and watch MySQL
Keep `database/verify_queries.sql` open in Workbench and re-run the SELECTs after each step.

| Website action | Expected in MySQL |
|---|---|
| Register | New row in `users`, `password_hash` starts with `$2a$` |
| Register the same email again | Error shown, no new row |
| Admin adds a scholarship | Row in `scholarships`, INSERT in `audit_logs` |
| Admin edits it | New values, UPDATE in `audit_logs` |
| Admin deletes it | Row gone, DELETE in `audit_logs` |
| Student saves | Row in `saved_scholarships` |
| Student removes it | Row gone |

The live database is the source of truth. The `.sql` files do not change when the website is used.

## 12. Analytics in Workbench
Run `database/analytics_queries.sql`. The website runs the same queries. Rebuild (restart) after editing that file, and keep each query ending in a single `;` with no `;` inside its comments.

## 13. Postman
Import `postman/scholarship-finder.postman_collection.json`. Set the `password` variable, then run requests 1, 2, 3 in order. For admin requests, make that account an admin and log in again.

## 14. Push to GitHub
Create an empty repository on github.com, then in the `scholarship-finder` folder:

    git init
    git add .
    git status          (check that .env is NOT listed)
    git commit -m "Scholarship Finder DBMS project"
    git branch -M main
    git remote add origin https://github.com/YOUR-USERNAME/scholarship-finder.git
    git push -u origin main

## Troubleshooting
| Message | Fix |
|---|---|
| Access denied for user | Password in `.env` does not match step 4 |
| Communications link failure | Start the MySQL service |
| Public Key Retrieval is not allowed | Local use only: add `?allowPublicKeyRetrieval=true` to `DB_URL` |
| Port 8080 in use | Change `SERVER_PORT` and `APP_BASE_URL` |

## Database Tables & Relationships

```mermaid
erDiagram
    users ||--o| student_profiles : "has profile"
    users ||--o{ saved_scholarships : "saves"
    scholarships ||--o{ saved_scholarships : "saved by"
    scholarships ||--o{ scholarship_courses : "allows"
    users ||--o{ notifications : "receives"
    scholarships ||--o{ notifications : "triggers"
    users ||--o{ password_resets : "requests"
```

| Table | Purpose |
|---|---|
| `users` | Stores `STUDENT` and `ADMIN` accounts, BCrypt `password_hash`, and optional `google_sub`. |
| `student_profiles` | Stores each student's academic level, course, year, Class 12 %, income, gender, and domicile. |
| `scholarships` | Stores scholarship details, verified amounts, eligibility rules, deadlines, and URLs. |
| `scholarship_courses` | Normalised child table listing eligible courses per scholarship (1NF). |
| `saved_scholarships` | Junction table linking `users` and `scholarships` with `UNIQUE (user_id, scholarship_id)`. |
| `notifications` | Tracks scheduled deadline reminder emails (`PENDING`, `SENT`, `FAILED`) without duplicates. |
| `password_resets` | Stores SHA-256 hashed reset tokens with expiry and `used_at` timestamps. |
| `audit_logs` | Records `INSERT`, `UPDATE`, and `DELETE` JSON snapshots from `scholarships` triggers. |

## What has been tested
Tested against local MySQL `scholarship_finder_db` and Spring Boot (`http://localhost:8080`):
- `mvn clean test` in `backend/`: compiles all 33 Java source files and passes `EligibilityRulesTest` (4/4 unit tests).
- End-to-end API + MySQL verification:
  - [x] app starts on `http://localhost:8080` and connects to `jdbc:mysql://localhost:3306/scholarship_finder_db` as `scholarship_finder_app`
  - [x] sample data loaded (`Reliance Foundation Undergraduate Scholarship`, `FFE Scholarship (Engineering, Medicine and Law)`)
  - [x] register (BCrypt `$2a$` hash stored in `users`), duplicate email rejected (`409`), login (`200`), invalid login rejected (`401`), logout (`204`)
  - [x] listing, search, provider/level filters, stats, scholarship details
  - [x] eligibility checker, student profile update (`student_profiles`), student dashboard, deadline tracker
  - [x] save and remove scholarship (`saved_scholarships`)
  - [x] student blocked from admin API (`403`)
  - [x] admin login, add/update/delete scholarship, analytics (`analytics_queries.sql`)
- **Requires `root` in MySQL Workbench (`Scholarship Finder Local`):** run `database/triggers.sql`, `database/views.sql`, and `database/procedures.sql` (the least-privilege `scholarship_finder_app` user intentionally does not have `CREATE TRIGGER`/`CREATE VIEW`/`CREATE PROCEDURE` privileges).
- **Not tested (optional external credentials):** Gmail SMTP reminders (`MAIL_USERNAME`/`MAIL_APP_PASSWORD`) and Google Sign-In (`GOOGLE_CLIENT_ID`/`GOOGLE_CLIENT_SECRET`).

## Limits
No rate limiting on login or password reset; suitable for local demonstration, not public hosting.
