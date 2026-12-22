-- Run these in Workbench after using the website, to see the live changes.
USE scholarship_finder_db;
SELECT id, full_name, email, password_hash, role, created_at FROM users;
SELECT * FROM student_profiles;
SELECT * FROM scholarships;
SELECT * FROM scholarship_courses;
SELECT * FROM saved_scholarships;
SELECT * FROM notifications;
SELECT * FROM password_resets;
SELECT * FROM audit_logs ORDER BY id DESC;

SELECT * FROM scholarship_summary_view;
SELECT * FROM student_saved_scholarships_view;
CALL sp_scholarships_by_level('UNDERGRADUATE');

SELECT u.full_name, s.name, ss.saved_at
FROM saved_scholarships ss
INNER JOIN users u ON u.id = ss.user_id
INNER JOIN scholarships s ON s.id = ss.scholarship_id;

-- Make yourself admin: register on the website first, put your email below, run, log in again.
-- UPDATE users SET role = 'ADMIN' WHERE email = 'your.name@gmail.com';
