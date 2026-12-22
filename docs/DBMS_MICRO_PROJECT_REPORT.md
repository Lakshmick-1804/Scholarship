<div align="center">

### VISVESVARAYA TECHNOLOGICAL UNIVERSITY
**“Jnana Sangama”, Belgaum 590014**

*A Micro Project Report On*

# Scholarship Finder Website

*Submitted in partial fulfillment of the requirements for the completion of the course*  
*Database Management Systems (26CS3IPDBM)*  
In  
**Third Semester of Engineering**  
*By*

| | | | |
|:---:|:---:|:---:|:---:|
| **Laasya Gulur Deepak** | **Lakshmi C K** | **Lakshmikantha V L** | **Laxmi Danappa Rathod** |
| **1WA25CS115** | **1WA25CS115** | **1WA25CS116** | **1WA25CS117** |

*Under the guidance of*  
**Guide Name**  
Designation, Department of CSE, BMSCE

*Project carried out at*  
**BMS College of Engineering, Bangalore**  
*(Autonomous College under VTU)*  
Bull Temple Road, Basavanagudi, Bangalore - 560019

</div>

---

<div align="center">

### B.M.S College of Engineering, Bangalore-560019

## <u>CERTIFICATE</u>

</div>

This is to certify that the micro project work entitled **“Scholarship Finder Website”** carried out by **Laasya Gulur Deepak (1WA25CS115)**, **Lakshmi C K (1WA25CS115)**, **Lakshmikantha V L (1WA25CS116)** and **Laxmi Danappa Rathod (1WA25CS117)** bona fide students of BMS College of Engineering in partial fulfillment for the completion of the course **“Database Management Systems (26CS3IPDBM)”** in **Third Semester of Engineering** of BMS College of Engineering during the year **2026-27** is found to be satisfactory.

<br><br>

**Signature of the Guide** &nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp; **Signature of the HOD**

<br><br>

**Name of the examiners** &nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp; **Signature with date**  
1.  
2.  

---

## <u>CONTENT</u>

1. Problem Statement  
2. Design  
   2.1 ER Diagram  
   2.2 Schema Diagram  
   2.3 Normalization  
3. Implementation  
   3.1 Table Creation (DDL)  
   3.2 Data Insertion (DML)  
   3.3 SQL Queries and Data Analysis  
   3.4 Frontend and Backend  
4. Output  
5. Conclusion  
6. References  

---

## 1. PROBLEM STATEMENT

Students seeking financial aid often struggle with scattered scholarship announcements, inconsistent eligibility rules, and missed application deadlines. When scholarship details are tracked manually or in flat spreadsheets, it becomes difficult to answer basic questions: which scholarships are currently open, which schemes match a student's education level, percentage, and family income, and which saved deadlines are closing soon. Repeated data entry also leads to duplicate records, broken links, and unverified amounts. A relational database is therefore required to store scholarship criteria, student profiles, saved bookmarks, and audit history in a structured schema with enforced integrity constraints.

The project, **Scholarship Finder Website**, implements a normalized MySQL 8 relational database (`scholarship_finder_db`) and a full-stack web application built with **Java 17, Spring Boot, Spring Data JPA, Maven, BCrypt**, and **HTML, CSS, and Vanilla JavaScript**. The specific objectives are to:

- Store user accounts (`STUDENT` and `ADMIN`), student academic/eligibility profiles, verified scholarships, allowed courses, saved bookmarks, password reset tokens, notifications, and audit logs in a structured relational schema.
- Provide dynamic search and filtering by keyword (`LIKE`), education level, course, family income limit, and deadline status.
- Evaluate student eligibility against stored criteria (`ELIGIBLE`, `NOT_ELIGIBLE`, `CHECK_MANUALLY`) without inventing unverified data (`NULL` is displayed as `"Unavailable"`).
- Allow students to save/remove scholarships without duplicates (`UNIQUE (user_id, scholarship_id)`) and track upcoming deadlines.
- Enforce role-based access control (`STUDENT` vs `ADMIN`), BCrypt password hashing, and database-level audit triggers (`AFTER INSERT`, `AFTER UPDATE`, `AFTER DELETE`) on `scholarships`.
- Demonstrate DBMS concepts including DDL, DML, joins (`INNER JOIN`, `LEFT JOIN`), subqueries (`>`, `NOT EXISTS`), aggregate functions (`COUNT`, `SUM`, `AVG`, `MIN`, `MAX`), `GROUP BY`, `HAVING`, views, stored procedures, triggers, and transactions.

**Scope and users:** The application serves two roles: **Students**, who register with `@gmail.com` accounts, maintain their 1:1 academic profile, check eligibility, save scholarships, and track deadlines; and **Administrators**, who manage scholarships (CRUD), view registered users, and inspect audit logs.

---

## 2. DESIGN

### 2.1 ER Diagram

The ER model consists of 8 tables in `scholarship_finder_db`: `users`, `student_profiles`, `scholarships`, `scholarship_courses`, `saved_scholarships`, `password_resets`, `notifications`, and `audit_logs`.

```mermaid
erDiagram
    users ||--o| student_profiles : "has (1:1)"
    users ||--o{ saved_scholarships : "saves (1:M)"
    scholarships ||--o{ saved_scholarships : "saved in (1:M)"
    scholarships ||--o{ scholarship_courses : "allows (1:M)"
    users ||--o{ password_resets : "requests (1:M)"
    users ||--o{ notifications : "receives (1:M)"
    scholarships ||--o{ notifications : "triggers (1:M)"
```

| Relationship | Cardinality | Participation / Meaning |
|---|---|---|
| `users` — `student_profiles` | 1 : 1 | A user has at most one profile (`UNIQUE (user_id)`); each profile belongs to one user (`ON DELETE CASCADE`). |
| `users` — `scholarships` (via `saved_scholarships`) | M : N | A student can save many scholarships; a scholarship can be saved by many students. `UNIQUE (user_id, scholarship_id)` prevents duplicates. |
| `scholarships` — `scholarship_courses` | 1 : N | A scholarship may specify multiple allowed courses; each row stores one atomic course name. |
| `users` — `password_resets` | 1 : M | A user can request multiple password resets; each token belongs to one user. |
| `users` — `notifications` | 1 : M | A user can receive multiple deadline reminders; each notification belongs to one user. |
| `scholarships` — `notifications` | 1 : M | A scholarship can generate multiple reminders; each notification references one scholarship. |
| `audit_logs` | Independent | Intentionally has no foreign key so audit history survives `DELETE` operations on `scholarships`. |

### 2.2 Schema Diagram

- `users`: <u>`id`</u>, `full_name`, `email` (UNIQUE), `password_hash`, `google_sub` (UNIQUE), `role`, `created_at`
- `student_profiles`: <u>`id`</u>, `user_id` (FK → `users.id`, UNIQUE), `education_level`, `course`, `year_of_study`, `class12_pct`, `class12_year`, `family_income`, `gender`, `domicile_state`, `indian_citizen`, `regular_fulltime`, `updated_at`
- `scholarships`: <u>`id`</u>, `name`, `provider`, `description`, `amount`, `amount_note`, `education_level`, `min_year`, `max_year`, `min_class12_pct`, `min_class12_year`, `max_family_income`, `gender`, `domicile_state`, `requires_indian_citizen`, `requires_regular_fulltime`, `other_criteria`, `criteria_complete`, `deadline`, `application_url`, `source_url`, `verified_on`, `created_at`, `updated_at`
- `scholarship_courses`: <u>`scholarship_id` (FK → `scholarships.id`), `course`</u>
- `saved_scholarships`: <u>`id`</u>, `user_id` (FK → `users.id`), `scholarship_id` (FK → `scholarships.id`), `saved_at`
- `password_resets`: <u>`id`</u>, `user_id` (FK → `users.id`), `token_hash` (UNIQUE), `expires_at`, `used_at`
- `notifications`: <u>`id`</u>, `user_id` (FK → `users.id`), `scholarship_id` (FK → `scholarships.id`), `deadline`, `days_before`, `status`, `sent_at`
- `audit_logs`: <u>`id`</u>, `table_name`, `record_id`, `action`, `actor_user_id`, `old_values` (JSON), `new_values` (JSON), `changed_at`

### 2.3 Normalization (1NF, 2NF, 3NF)

- **1NF (First Normal Form):** Every column stores atomic values. Allowed courses are separated into `scholarship_courses (scholarship_id, course)` rather than a comma-separated list on `scholarships`.
- **2NF (Second Normal Form):** All `AUTO_INCREMENT` tables have single-column primary keys, so partial dependencies cannot occur. `scholarship_courses` has composite primary key `(scholarship_id, course)` and no non-key attributes.
- **3NF (Third Normal Form):** Non-key attributes depend only on their table's primary key. Login credentials (`users`) are separated from academic eligibility attributes (`student_profiles`), and `saved_scholarships` stores only foreign keys and `saved_at` without duplicating scholarship or user details. (`notifications.deadline` is kept intentionally so a changed deadline triggers a new reminder.)

---

## 3. IMPLEMENTATION

### 3.1 Table Creation (DDL)

The schema is defined in `database/schema.sql` and `database/triggers.sql` using `ENGINE=InnoDB` and `utf8mb4`:

```sql
CREATE DATABASE IF NOT EXISTS scholarship_finder_db CHARACTER SET utf8mb4;
USE scholarship_finder_db;

CREATE TABLE IF NOT EXISTS users (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  full_name     VARCHAR(100) NOT NULL,
  email         VARCHAR(150) NOT NULL UNIQUE,
  password_hash VARCHAR(100) NULL,
  google_sub    VARCHAR(64)  NULL UNIQUE,
  role          VARCHAR(10)  NOT NULL DEFAULT 'STUDENT',
  created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT chk_users_role CHECK (role IN ('STUDENT','ADMIN'))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS student_profiles (
  id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id            BIGINT NOT NULL UNIQUE,
  education_level    VARCHAR(20) NOT NULL,
  course             VARCHAR(80) NOT NULL,
  year_of_study      INT NOT NULL,
  class12_pct        DECIMAL(5,2) NOT NULL,
  class12_year       INT NOT NULL,
  family_income      DECIMAL(12,2) NOT NULL,
  gender             VARCHAR(10) NULL,
  domicile_state     VARCHAR(60) NULL,
  indian_citizen     BOOLEAN NOT NULL DEFAULT TRUE,
  regular_fulltime   BOOLEAN NOT NULL DEFAULT TRUE,
  updated_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_profile_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT chk_profile_level CHECK (education_level IN ('DIPLOMA','UNDERGRADUATE','POSTGRADUATE')),
  CONSTRAINT chk_profile_year CHECK (year_of_study BETWEEN 1 AND 6),
  CONSTRAINT chk_profile_pct CHECK (class12_pct BETWEEN 0 AND 100),
  CONSTRAINT chk_profile_income CHECK (family_income >= 0)
) ENGINE=InnoDB;
```
*(Full DDL for `scholarships`, `scholarship_courses`, `saved_scholarships`, `password_resets`, `notifications`, `audit_logs`, and triggers is in `database/schema.sql` and `database/triggers.sql`.)*

### 3.2 Data Insertion (DML)

Verified sample scholarships are inserted via `database/sample_data.sql` (`Reliance Foundation Undergraduate Scholarship` and `FFE Scholarship (Engineering, Medicine and Law)`), with unverified fields stored as `NULL` (`"Unavailable"` on the UI).

### 3.3 SQL Queries and Data Analysis

**Query 1:** Overview counts using scalar subqueries (`COUNT()`):
```sql
SELECT (SELECT COUNT(*) FROM users WHERE role = 'STUDENT') AS students,
       (SELECT COUNT(*) FROM scholarships) AS scholarships,
       (SELECT COUNT(*) FROM saved_scholarships) AS saved;
```
**Insight:** Displays live counts of registered students, scholarships, and saved entries.

**Query 2:** Scholarship amount statistics (`COUNT`, `SUM`, `AVG`, `MIN`, `MAX`):
```sql
SELECT COUNT(amount) AS with_known_amount, SUM(amount) AS total_amount,
       ROUND(AVG(amount), 2) AS average_amount, MIN(amount) AS lowest_amount,
       MAX(amount) AS highest_amount
FROM scholarships;
```
**Insight:** Computes summary statistics while ignoring `NULL` (unavailable) amounts.

**Query 3:** Providers offering multiple scholarships (`GROUP BY`, `HAVING`):
```sql
SELECT provider, COUNT(*) AS total
FROM scholarships
GROUP BY provider
HAVING COUNT(*) >= 2
ORDER BY total DESC, provider;
```
**Insight:** Filters grouped providers to show only those offering 2 or more scholarships.

**Query 4:** Saves for every scholarship including zero (`LEFT JOIN`):
```sql
SELECT s.name, COUNT(ss.id) AS saves
FROM scholarships s
LEFT JOIN saved_scholarships ss ON ss.scholarship_id = s.id
GROUP BY s.id, s.name
ORDER BY saves DESC, s.name;
```
**Insight:** Shows popularity of all scholarships, keeping unsaved scholarships with `0` saves.

**Query 5:** Scholarships with above-average amount (`Subquery`):
```sql
SELECT name, amount
FROM scholarships
WHERE amount > (SELECT AVG(amount) FROM scholarships)
ORDER BY amount DESC;
```
**Insight:** Compares each scholarship's amount against the overall average.

### 3.4 Frontend and Backend

- **Frontend:** HTML, CSS (`frontend/css/style.css`), and Vanilla JavaScript (`common.js`, `auth.js`, `scholarships.js`, `student.js`, `admin.js`) using `fetch()` with CSRF (`X-XSRF-TOKEN`) and session cookies.
- **Backend:** Java 17, Spring Boot 4.1.0, Spring Data JPA, Spring Security (BCrypt + role-based access control), and `mysql-connector-j` connecting to `jdbc:mysql://localhost:3306/scholarship_finder_db`.
- **API Request Flow:** Browser `fetch()` → Spring Boot `@RestController` (`AuthController`, `ScholarshipController`, `StudentController`, `AdminController`) → `@Service` (`AuthService`, `ScholarshipService`, `AnalyticsService`, `AuditLogService`, `MailService`, `ReminderService`) → Spring Data JPA / `JdbcTemplate` → MySQL 8 (`scholarship_finder_db`).

---

## 4. OUTPUT

*(Paste your captured screenshots from `http://localhost:8080` and MySQL Workbench here before printing/submitting:)*
- **Fig 4.1:** Home Page (`index.html`) with live stats and smart search.
- **Fig 4.2:** Scholarships Listing (`scholarships.html`) with filters and sorting.
- **Fig 4.3:** Eligibility Checker (`eligibility.html`) and Student Profile (`profile.html`).
- **Fig 4.4:** Admin Dashboard (`admin-dashboard.html`) with stats, Registered Users, and Recent Activity / Audit Logs.
- **Fig 4.5:** MySQL Workbench query output (`SELECT * FROM audit_logs;`).

---

## 5. CONCLUSION

The **Scholarship Finder Website** was successfully designed and implemented as a DBMS micro-project using **MySQL 8**, **Java 17 / Spring Boot**, and **HTML / CSS / Vanilla JavaScript**. The database demonstrates 1NF, 2NF, and 3NF normalization, primary and foreign keys, `CHECK` and `UNIQUE` constraints, indexes, views, stored procedures, triggers, and aggregate/join/subquery analytics. Future enhancements include deploying to a public cloud host with HTTPS and expanding verified scholarship datasets.

---

## 6. REFERENCES

1. Ramez Elmasri and Shamkant B. Navathe, *Fundamentals of Database Systems*, 7th ed., Pearson, 2016.
2. Raghu Ramakrishnan and Johannes Gehrke, *Database Management Systems*, 3rd ed., McGraw-Hill, 2003.
3. Oracle Corporation, *MySQL 8.0 Reference Manual*, https://dev.mysql.com/doc/refman/8.0/en/.
4. Spring Boot & Spring Data JPA Documentation, https://spring.io/projects/spring-boot.
