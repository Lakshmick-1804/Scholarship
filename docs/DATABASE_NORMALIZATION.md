# Database Normalization (`scholarship_finder_db`)

## 1. First Normal Form (1NF)
- **Rule**: Atomic values only, no repeating groups or comma-separated lists, and every table has a primary key.
- **How achieved**:
  - Allowed courses are stored in `scholarship_courses (scholarship_id, course)` with a composite primary key `(scholarship_id, course)` instead of a comma-separated `courses` column on `scholarships`.
  - Every table has an explicit `PRIMARY KEY`.

## 2. Second Normal Form (2NF)
- **Rule**: Already in 1NF, and every non-key attribute depends on the entire candidate key (no partial dependencies).
- **How achieved**:
  - All single-column `AUTO_INCREMENT` primary key tables (`users`, `student_profiles`, `scholarships`, `saved_scholarships`, `password_resets`, `notifications`, `audit_logs`) have no partial dependencies by definition.
  - `scholarship_courses` has composite primary key `(scholarship_id, course)` and no non-key columns, so partial dependency is impossible.

## 3. Third Normal Form (3NF)
- **Rule**: Already in 2NF, and no transitive dependencies (non-key attributes depend only on the key).
- **How achieved**:
  - Authentication/account data (`users`) is separated from academic/eligibility attributes (`student_profiles`).
  - `saved_scholarships` stores only `(id, user_id, scholarship_id, saved_at)` without duplicating scholarship name/provider or student email.
  - **Deliberate exception**: `notifications.deadline` is kept alongside `scholarship_id` so that if a scholarship's deadline is updated, a new reminder can be triggered for the new deadline.

## 4. BCNF
- Every determinant in all 8 tables is a candidate key, so the schema satisfies BCNF without further splitting.
