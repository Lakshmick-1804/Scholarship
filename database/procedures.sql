-- Run after schema.sql in MySQL Workbench.
-- Simple stored procedures for DBMS demonstration.
USE scholarship_finder_db;

DROP PROCEDURE IF EXISTS sp_scholarships_by_level;
DROP PROCEDURE IF EXISTS sp_student_saved_scholarships;

DELIMITER $$
CREATE PROCEDURE sp_scholarships_by_level(IN p_level VARCHAR(20))
BEGIN
  SELECT id, name, provider, amount, education_level, deadline, application_url
  FROM scholarships
  WHERE education_level = p_level
  ORDER BY (deadline IS NULL), deadline, name;
END$$

CREATE PROCEDURE sp_student_saved_scholarships(IN p_user_id BIGINT)
BEGIN
  SELECT s.id, s.name, s.provider, s.amount, s.deadline, ss.saved_at
  FROM saved_scholarships ss
  INNER JOIN scholarships s ON s.id = ss.scholarship_id
  WHERE ss.user_id = p_user_id
  ORDER BY (s.deadline IS NULL), s.deadline, s.name;
END$$
DELIMITER ;
