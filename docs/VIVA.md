# DBMS Viva Notes — Scholarship Finder

## 1. What is this project?
**Scholarship Finder** is a full-stack web application that helps students discover verified scholarships, check their eligibility against stored criteria, save scholarships, and track upcoming deadlines, while allowing admins to manage scholarships and view SQL-driven analytics.

## 2. Why did we use MySQL?
MySQL 8 is a reliable relational database management system (RDBMS) with InnoDB support for ACID transactions, foreign keys, `CHECK` constraints, views, stored procedures, triggers, and `JSON` columns—ideal for structured scholarship and user data.

## 3. Primary Key & Foreign Key
- **Primary Key:** A column (or combination of columns) that uniquely identifies every row in a table (e.g. `id` in `users` and `scholarships`, or `(scholarship_id, course)` in `scholarship_courses`).
- **Foreign Key:** A column that references the primary key of another table to enforce referential integrity (e.g. `saved_scholarships.user_id` references `users.id` with `ON DELETE CASCADE`).

## 4. Tables & Relationships
Database: `scholarship_finder_db` (8 InnoDB tables):
- `users`: `STUDENT` and `ADMIN` accounts, BCrypt `password_hash`, optional `google_sub`.
- `student_profiles`: 1-to-1 with `users` (`UNIQUE (user_id)`), stores academic level, course, year, Class 12 %, family income, gender, and domicile.
- `scholarships`: stores scholarship details, verified amounts, eligibility rules, deadlines, and URLs.
- `scholarship_courses`: 1-to-many from `scholarships`, stores allowed courses (keeps 1NF).
- `saved_scholarships`: many-to-many junction table between `users` and `scholarships` (`UNIQUE (user_id, scholarship_id)` prevents duplicate saves).
- `notifications`: 1-to-many from `users` and `scholarships`, tracks deadline reminder emails (`PENDING`, `SENT`, `FAILED`).
- `password_resets`: 1-to-many from `users`, stores SHA-256 hashed single-use reset tokens.
- `audit_logs`: stores `JSON` `old_values` and `new_values` for `scholarships` changes; intentionally has no foreign key so audit history survives scholarship deletion.

## 5. Normalisation
- `scholarship_courses` is a separate table because storing comma-separated courses in `scholarships` would violate **1NF**.
- Non-key attributes in `users`, `student_profiles`, and `scholarships` depend only on their primary keys (**2NF / 3NF**).
- `notifications.deadline` is stored intentionally so if a scholarship deadline changes, a new reminder can still be scheduled.

## 6. Key SQL Concepts Demonstrated
- **CRUD:** Create = `POST` (`INSERT`), Read = `GET` (`SELECT`), Update = `PUT` (`UPDATE`), Delete = `DELETE` (`DELETE`).
- **Joins:** `INNER JOIN` returns only scholarships that have been saved; `LEFT JOIN` returns all scholarships including those with `0` saves.
- **GROUP BY, HAVING & Aggregates:** `COUNT`, `SUM`, `AVG`, `MIN`, `MAX` ignore `NULL` (except `COUNT(*)`), so unverified scholarship amounts do not distort averages. `WHERE` filters rows before grouping; `HAVING` filters groups after `GROUP BY`.
- **Subqueries:** `WHERE amount > (SELECT AVG(amount) FROM scholarships)` and `NOT EXISTS (...)`.
- **Views (`views.sql`):** `scholarship_summary_view` (`LEFT JOIN` + `GROUP_CONCAT` + `COUNT`) and `student_saved_scholarships_view` (`INNER JOIN`).
- **Stored Procedures (`procedures.sql`):** `sp_scholarships_by_level(p_level)` and `sp_student_saved_scholarships(p_user_id)`.
- **Triggers (`triggers.sql`):** `AFTER INSERT`, `AFTER UPDATE`, and `AFTER DELETE` on `scholarships` write JSON snapshots to `audit_logs`.
- **Transactions:** Scholarship writes (scholarship + courses + audit actor) and password resets (mark token used + update password) execute atomically (ACID).

## 7. How the Website Connects to MySQL
- The frontend (`HTML/CSS/JS`) calls Spring Boot REST APIs (`/api/...`) on `http://localhost:8080`.
- Spring Boot reads `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` from `scholarship-finder/.env` via `application.properties`.
- Spring Data JPA / Hibernate (`MySQL Connector/J`) executes parameterized SQL against `jdbc:mysql://localhost:3306/scholarship_finder_db` as `scholarship_finder_app`.

## 8. How to Demonstrate CRUD in MySQL Workbench
1. Open MySQL Workbench and connect to **`Scholarship Finder Local`**.
2. Open `database/verify_queries.sql`.
3. Perform an action on `http://localhost:8080` (register a student, save a scholarship, or add/edit/delete a scholarship as admin).
4. Re-run the `SELECT` queries in `verify_queries.sql` to show the live changes in `users`, `student_profiles`, `saved_scholarships`, `scholarships`, and `audit_logs`.
