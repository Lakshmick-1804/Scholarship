-- Run after schema.sql in MySQL Workbench.
-- Useful views demonstrating JOINs and GROUP BY over normalized tables.
USE scholarship_finder_db;

CREATE OR REPLACE VIEW scholarship_summary_view AS
SELECT s.id,
       s.name,
       s.provider,
       s.education_level,
       s.amount,
       s.max_family_income,
       s.deadline,
       COALESCE(GROUP_CONCAT(DISTINCT sc.course ORDER BY sc.course SEPARATOR ', '), 'Any') AS allowed_courses,
       COUNT(DISTINCT ss.id) AS total_saves
FROM scholarships s
LEFT JOIN scholarship_courses sc ON sc.scholarship_id = s.id
LEFT JOIN saved_scholarships ss ON ss.scholarship_id = s.id
GROUP BY s.id, s.name, s.provider, s.education_level, s.amount, s.max_family_income, s.deadline;

CREATE OR REPLACE VIEW student_saved_scholarships_view AS
SELECT ss.id AS saved_id,
       u.id AS user_id,
       u.full_name,
       u.email,
       s.id AS scholarship_id,
       s.name AS scholarship_name,
       s.provider,
       s.amount,
       s.deadline,
       ss.saved_at
FROM saved_scholarships ss
INNER JOIN users u ON u.id = ss.user_id
INNER JOIN scholarships s ON s.id = ss.scholarship_id;
